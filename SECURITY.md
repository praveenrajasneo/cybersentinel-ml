# Security and intended use

This is a local academic prototype using synthetic data. It neither scans targets nor captures traffic, launches attacks, blocks connections, or queries third-party services. No credentials are needed to run it.

The web server binds to `127.0.0.1`, validates the Host header, accepts only GET requests on exact routes, rejects invalid numeric values and duplicate query keys, and does not enable CORS. Responses disable caching and include content-type and framing protections. The HTML has inline scripts/styles explicitly allowed by its content security policy; a production implementation should use a stricter asset policy.

Do not bind it publicly or place it behind a tunnel without redesigning access control and operational protections. It has no authentication, rate limiting, TLS termination, audit pipeline, or hardened multi-user server configuration. Loopback access is not protection against another local process.

The application does not store input, but its GET query values can be visible in browser history and other tooling. Use non-sensitive example aggregates only. Treat classifier output as an educational model result, never as authorization to block a user or declare a real attack.

Before introducing real data, obtain appropriate permission, remove identifiers, define feature provenance and observation scope, evaluate leakage and drift, and establish a documented response process. For code issues, describe the affected component and a minimal synthetic reproduction without including sensitive telemetry.
