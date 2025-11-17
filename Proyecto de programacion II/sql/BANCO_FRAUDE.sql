DROP DATABASE IF EXISTS banco_fraude;
CREATE DATABASE banco_fraude;
USE banco_fraude;

CREATE TABLE cuentas (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero_cuenta VARCHAR(20) UNIQUE NOT NULL,
    titular VARCHAR(100),
    saldo DOUBLE DEFAULT 0,
    bloqueada BOOLEAN DEFAULT FALSE
);

CREATE TABLE transacciones (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero_cuenta VARCHAR(20),
    tipo VARCHAR(50),
    monto DOUBLE,
    fecha DATETIME DEFAULT NOW(),
    FOREIGN KEY (numero_cuenta) REFERENCES cuentas(numero_cuenta)
);

CREATE TABLE alertas (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero_cuenta VARCHAR(20),
    descripcion VARCHAR(255),
    fecha DATETIME DEFAULT NOW()
);
