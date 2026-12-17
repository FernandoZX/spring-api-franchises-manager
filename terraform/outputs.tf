output "project_id" {
  description = "Id del proyecto de Atlas creado."
  value       = mongodbatlas_project.this.id
}

output "cluster_name" {
  description = "Nombre del clúster."
  value       = mongodbatlas_advanced_cluster.this.name
}

output "database_name" {
  description = "Valor para MONGODB_DATABASE."
  value       = var.database_name
}

output "mongodb_uri" {
  description = "Valor para MONGODB_URI, con el usuario y la clave (codificados para URL). Es sensible: léelo con `terraform output -raw mongodb_uri`."
  sensitive   = true
  value = replace(
    mongodbatlas_advanced_cluster.this.connection_strings.standard_srv,
    "mongodb+srv://",
    "mongodb+srv://${urlencode(mongodbatlas_database_user.app.username)}:${urlencode(local.db_password)}@"
  )
}
