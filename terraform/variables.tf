variable "org_id" {
  description = "Id de la organización de Atlas donde se crea el proyecto (Organization Settings)."
  type        = string
}

variable "project_name" {
  description = "Nombre del proyecto de Atlas que crea Terraform."
  type        = string
  default     = "spring-franchise-manager-app"
}

variable "cluster_name" {
  description = "Nombre del clúster de Atlas."
  type        = string
  default     = "franchise-manager"
}

variable "cloud_provider" {
  description = "Proveedor de nube donde corre el clúster gratuito (M0): AWS, GCP o AZURE."
  type        = string
  default     = "GCP"

  validation {
    condition     = contains(["AWS", "GCP", "AZURE"], var.cloud_provider)
    error_message = "cloud_provider debe ser AWS, GCP o AZURE."
  }
}

variable "region_name" {
  description = <<-EOT
    Región de Atlas del clúster. El formato depende de cloud_provider y tiene que coincidir con él:
    en GCP, p. ej. CENTRAL_US (us-central1, Iowa); en AWS, p. ej. US_EAST_1.
    El plan gratuito (M0) solo está disponible en algunas regiones de cada proveedor.
  EOT
  type        = string
  default     = "CENTRAL_US"
}

variable "database_name" {
  description = "Base de datos de la aplicación; coincide con MONGODB_DATABASE."
  type        = string
  default     = "franchise_manager"
}

variable "db_username" {
  description = "Usuario de base de datos que usará la aplicación."
  type        = string
  default     = "franchise_app"
}

variable "db_password" {
  description = "Clave del usuario de base de datos. Si no la defines, Terraform genera una de 24 caracteres solo con letras y números."
  type        = string
  default     = null
  sensitive   = true

  validation {
    condition     = var.db_password == null || length(var.db_password) >= 8
    error_message = "db_password debe tener al menos 8 caracteres."
  }
}

variable "allowed_cidrs" {
  description = <<-EOT
    Rangos CIDR con permiso para conectarse al clúster (Network Access), p. ej. ["203.0.113.10/32"].
    "0.0.0.0/0" deja entrar a cualquier IP: úsalo solo como paso temporal.
  EOT
  type        = list(string)

  validation {
    condition     = length(var.allowed_cidrs) > 0
    error_message = "Indica al menos un CIDR en allowed_cidrs; sin él ninguna IP podría conectarse."
  }
}
