# Persistencia de Franchise Manager en MongoDB Atlas: proyecto, clúster gratuito (M0),
# usuario de la aplicación y lista de IPs permitidas.

resource "mongodbatlas_project" "this" {
  org_id = var.org_id
  name   = var.project_name
}

# Clúster gratuito (M0). Atlas permite un solo clúster gratuito por proyecto, por eso el
# proyecto se crea aparte en vez de reutilizar uno que ya tenga el suyo.
resource "mongodbatlas_advanced_cluster" "this" {
  project_id   = mongodbatlas_project.this.id
  name         = var.cluster_name
  cluster_type = "REPLICASET"

  replication_specs = [{
    region_configs = [{
      provider_name         = "TENANT"
      backing_provider_name = var.cloud_provider
      region_name           = var.region_name
      priority              = 7

      electable_specs = {
        instance_size = "M0"
      }
    }]
  }]
}

# Si no defines db_password, se genera una clave solo con letras y números.
resource "random_password" "db_user" {
  count = var.db_password == null ? 1 : 0

  length  = 24
  special = false
}

locals {
  db_password = var.db_password != null ? var.db_password : random_password.db_user[0].result
}

# readWrite + dbAdmin sobre la base de la aplicación. Las migraciones de Flamingock crean colecciones
# e índices y cambian validadores (collMod), y Flamingock guarda su registro en la misma base.
resource "mongodbatlas_database_user" "app" {
  project_id         = mongodbatlas_project.this.id
  username           = var.db_username
  password           = local.db_password
  auth_database_name = "admin"

  roles {
    role_name     = "readWrite"
    database_name = var.database_name
  }

  roles {
    role_name     = "dbAdmin"
    database_name = var.database_name
  }

  scopes {
    name = mongodbatlas_advanced_cluster.this.name
    type = "CLUSTER"
  }
}

resource "mongodbatlas_project_ip_access_list" "allowed" {
  for_each = toset(var.allowed_cidrs)

  project_id = mongodbatlas_project.this.id
  cidr_block = each.value
  comment    = "Franchise Manager (Terraform)"
}
