vault {
  address = "https://vault-server:8200"
  retry {
    num_retries = 5
  }
}

auto_auth {
  method {
    type = "cert"
    config = {
      client_cert = "/vault/config/certs/client-cert.pem"
      client_key  = "/vault/config/certs/client-key.pem"
      ca_cert     = "/vault/config/certs/ca.pem"
    }
  }

  sink {
    type = "file"
    config = {
      path = "/vault/config/creds/token"
      mode = 0640
    }
  }
}

template {
  source      = "/vault/config/template/application.properties.tmpl"
  destination = "/vault/secrets/application.properties"
  command     = "echo 'Configuration updated at' $(date)"
}
