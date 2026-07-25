# JWT keys

Generate a development key pair from the service directory:

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
openssl rsa -pubout -in keys/private.pem -out keys/public.pem
chmod 600 keys/private.pem
```

`private.pem` belongs only to IAM. Copy only `public.pem` to services that validate access tokens.
PEM files in this directory are ignored by Git.
