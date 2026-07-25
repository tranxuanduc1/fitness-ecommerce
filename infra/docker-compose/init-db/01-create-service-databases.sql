SELECT 'CREATE DATABASE commerce_core_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'commerce_core_db')\gexec

SELECT 'CREATE DATABASE order_payment_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'order_payment_db')\gexec

SELECT 'CREATE DATABASE auth_iam_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'auth_iam_db')\gexec
