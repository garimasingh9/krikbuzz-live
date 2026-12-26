# Security

Passwords are BCrypt hashes, public registration always assigns `FAN`, and JWTs are signed/expiring. Bearer tokens are held only in application memory by the reference client design; production deployments should prefer secure HttpOnly same-site cookies if the API architecture permits. Configure allowed origins and all secrets with environment variables. Treat chat and questions as untrusted text.
