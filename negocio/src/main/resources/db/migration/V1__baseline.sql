-- V1: esquema base de UniCine generado desde las entidades JPA.
-- MySQL 8.0, utf8mb4_unicode_ci. No editar una migración ya aplicada.
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS=0;

CREATE TABLE `administrador` (
  `cedula` int NOT NULL,
  `apellido` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `correo` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `administrador_teatro` (
  `cedula` int NOT NULL,
  `apellido` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `correo` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `ciudad` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `cliente` (
  `cedula` int NOT NULL,
  `apellido` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `correo` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `estado` bit(1) NOT NULL,
  `fecha_nacimiento` date NOT NULL,
  PRIMARY KEY (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `cliente_telefonos` (
  `cliente_cedula` int NOT NULL,
  `telefonos` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  KEY `FKd3ajhjxa4tvljy9xkst8djamw` (`cliente_cedula`),
  CONSTRAINT `FKd3ajhjxa4tvljy9xkst8djamw` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `coleccion` (
  `estado_pelicula_propio` enum('EN_ESPERA','FAVORITO','VISTO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `notificacion_activa` bit(1) NOT NULL,
  `puntuacion` double DEFAULT NULL,
  `pelicula_id` int NOT NULL,
  `cliente_cedula` int NOT NULL,
  PRIMARY KEY (`cliente_cedula`,`pelicula_id`),
  KEY `FK5etln4s39dl22jqwwkqs0r1gg` (`pelicula_id`),
  CONSTRAINT `FK5etln4s39dl22jqwwkqs0r1gg` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`),
  CONSTRAINT `FKe0uhn2sidlxd7ipy6bgrp8n6f` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`),
  CONSTRAINT `coleccion_chk_1` CHECK ((`puntuacion` <= 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `comentario` (
  `id` int NOT NULL AUTO_INCREMENT,
  `dislikes` int NOT NULL,
  `fecha` datetime(6) NOT NULL,
  `likes` int NOT NULL,
  `texto` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cliente_cedula` int NOT NULL,
  `pelicula_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKisi36136vwpra9bf46eihmspv` (`cliente_cedula`),
  KEY `FKhrf4rufkti4p7wm8tcfv4wd1b` (`pelicula_id`),
  CONSTRAINT `FKhrf4rufkti4p7wm8tcfv4wd1b` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`),
  CONSTRAINT `FKisi36136vwpra9bf46eihmspv` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `compra` (
  `id` int NOT NULL AUTO_INCREMENT,
  `estado` bit(1) NOT NULL,
  `fecha_compra` datetime(6) NOT NULL,
  `fecha_pelicula` datetime(6) NOT NULL,
  `medio_pago` enum('DAVIPLATA','MASTERCARD','MERCADOPAGO','NEQUI','VISA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `valor_total` double NOT NULL,
  `cliente_cedula` int NOT NULL,
  `cupon_cliente_id` int DEFAULT NULL,
  `funcion_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK4tvqug6ahqq79i73jnqnlki4k` (`cupon_cliente_id`),
  KEY `FK1rb7l90hl0p7lghdrpon6la60` (`cliente_cedula`),
  KEY `FKe6j9ufmjemmdvkk711jxvcpbk` (`funcion_id`),
  CONSTRAINT `FK1rb7l90hl0p7lghdrpon6la60` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`),
  CONSTRAINT `FKe6j9ufmjemmdvkk711jxvcpbk` FOREIGN KEY (`funcion_id`) REFERENCES `funcion` (`id`),
  CONSTRAINT `FKs4gjpmfvld15t4ghov8lj3u5d` FOREIGN KEY (`cupon_cliente_id`) REFERENCES `cupon_cliente` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `compra_confiteria` (
  `id` int NOT NULL AUTO_INCREMENT,
  `precio` double NOT NULL,
  `unidades` int NOT NULL,
  `compra_id` int NOT NULL,
  `presentacion_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKf4wkyallxu8dwno9utdmpjb0d` (`compra_id`),
  KEY `FKwll2sqasjqhw9duyoqc62wwm` (`presentacion_id`),
  CONSTRAINT `FKf4wkyallxu8dwno9utdmpjb0d` FOREIGN KEY (`compra_id`) REFERENCES `compra` (`id`),
  CONSTRAINT `FKwll2sqasjqhw9duyoqc62wwm` FOREIGN KEY (`presentacion_id`) REFERENCES `confiteria_presentacion` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `confiteria` (
  `id` int NOT NULL AUTO_INCREMENT,
  `categoria` enum('BEBIDA','COMBO','DULCE','OTROS','SNACK') COLLATE utf8mb4_unicode_ci NOT NULL,
  `descripcion` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `confiteria_presentacion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `fecha_expiracion_temporal` datetime(6) DEFAULT NULL,
  `porcion` double NOT NULL,
  `precio` double NOT NULL,
  `precio_base` double DEFAULT NULL,
  `unidad_medida` enum('G','KG','L','ML','OZ','PAQUETE','UNIDAD') COLLATE utf8mb4_unicode_ci NOT NULL,
  `confiteria_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKkto4muclwnrjt6k0c68tkfohu` (`confiteria_id`),
  CONSTRAINT `FKkto4muclwnrjt6k0c68tkfohu` FOREIGN KEY (`confiteria_id`) REFERENCES `confiteria` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `cupon` (
  `id` int NOT NULL AUTO_INCREMENT,
  `criterio` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `descripcion` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `descuento` double NOT NULL,
  `fecha_vencimiento` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `cupon_chk_1` CHECK ((`descuento` <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `cupon_cliente` (
  `id` int NOT NULL AUTO_INCREMENT,
  `estado` bit(1) NOT NULL,
  `cliente_cedula` int NOT NULL,
  `cupon_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK8versvffgsyvcpc6yvesgpd9m` (`cliente_cedula`),
  KEY `FKqfymqeasbhcjw8b6j7ta51wr4` (`cupon_id`),
  CONSTRAINT `FK8versvffgsyvcpc6yvesgpd9m` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`),
  CONSTRAINT `FKqfymqeasbhcjw8b6j7ta51wr4` FOREIGN KEY (`cupon_id`) REFERENCES `cupon` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `distribucion_silla` (
  `id` int NOT NULL AUTO_INCREMENT,
  `columnas` int NOT NULL,
  `esquema` json NOT NULL,
  `filas` int NOT NULL,
  `total_sillas` int NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `entrada` (
  `id` int NOT NULL AUTO_INCREMENT,
  `columna` int NOT NULL,
  `fila` int NOT NULL,
  `precio` double NOT NULL,
  `compra_id` int NOT NULL,
  `funcion_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKm3nr5t04syx8qmst9yy3qpaut` (`fila`,`columna`,`funcion_id`),
  KEY `FKtoed09qqt5s5sh90ajls1b3pg` (`compra_id`),
  KEY `FKovxf0dko2rwo35kbh9xv61mok` (`funcion_id`),
  CONSTRAINT `FKovxf0dko2rwo35kbh9xv61mok` FOREIGN KEY (`funcion_id`) REFERENCES `funcion` (`id`),
  CONSTRAINT `FKtoed09qqt5s5sh90ajls1b3pg` FOREIGN KEY (`compra_id`) REFERENCES `compra` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `funcion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `formato` enum('DOBLADO','SUBTITULADO') COLLATE utf8mb4_unicode_ci NOT NULL,
  `precio` double NOT NULL,
  `horario_id` int NOT NULL,
  `pelicula_id` int NOT NULL,
  `sala_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKs5x2ca8ssssf4r017j1nm4bqq` (`horario_id`),
  KEY `FKrg3moehotogvep1rxqgtb6swh` (`pelicula_id`),
  KEY `FKtduw4tg8j1ptlfh96j40mq988` (`sala_id`),
  CONSTRAINT `FK7r68fwvrvqcc7mxmxe51c58w4` FOREIGN KEY (`horario_id`) REFERENCES `horario` (`id`),
  CONSTRAINT `FKrg3moehotogvep1rxqgtb6swh` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`),
  CONSTRAINT `FKtduw4tg8j1ptlfh96j40mq988` FOREIGN KEY (`sala_id`) REFERENCES `sala` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `funcion_esquema` (
  `id` int NOT NULL AUTO_INCREMENT,
  `disponibles` int NOT NULL,
  `esquema_temporal` json DEFAULT NULL,
  `mantenimiento` int NOT NULL,
  `ocupadas` int NOT NULL,
  `funcion_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK938ns2nuka75d9lfd2iu08j0r` (`funcion_id`),
  CONSTRAINT `FK325r5pfjq7dqo8m8c4co9u43n` FOREIGN KEY (`funcion_id`) REFERENCES `funcion` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `historial_estado_pelicula` (
  `id` int NOT NULL AUTO_INCREMENT,
  `estado_anterior` enum('CARTELERA','ESTRENO','FUERA_CARTELERA','PENDIENTE','PREVENTA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `estado_nuevo` enum('CARTELERA','ESTRENO','FUERA_CARTELERA','PENDIENTE','PREVENTA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_cambio` datetime(6) NOT NULL,
  `pelicula_disposicion_ciudad_id` int NOT NULL,
  `pelicula_disposicion_pelicula_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9iyao1jl86xkdk7eyhvabr6n6` (`pelicula_disposicion_ciudad_id`,`pelicula_disposicion_pelicula_id`),
  CONSTRAINT `FK9iyao1jl86xkdk7eyhvabr6n6` FOREIGN KEY (`pelicula_disposicion_ciudad_id`, `pelicula_disposicion_pelicula_id`) REFERENCES `pelicula_disposicion` (`ciudad_id`, `pelicula_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `historial_precio_presentacion` (
  `id` int NOT NULL AUTO_INCREMENT,
  `fecha_cambio` datetime(6) NOT NULL,
  `porcentaje` int NOT NULL,
  `precio_anterior` double NOT NULL,
  `precio_nuevo` double NOT NULL,
  `tipo_cambio` enum('AUMENTO','DESCUENTO_TEMPORAL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `presentacion_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKnl4og5jo4nwdo1837i0n8lalm` (`presentacion_id`),
  CONSTRAINT `FKnl4og5jo4nwdo1837i0n8lalm` FOREIGN KEY (`presentacion_id`) REFERENCES `confiteria_presentacion` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `horario` (
  `id` int NOT NULL AUTO_INCREMENT,
  `fecha_fin` datetime(6) NOT NULL,
  `fecha_inicio` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `imagen` (
  `id` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `orden` int DEFAULT NULL,
  `es_principal` bit(1) DEFAULT NULL,
  `tipo_imagen` enum('AVATAR','BANNER','GALERIA','POSTER','PRODUCTO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `url` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `administrador_cedula` int DEFAULT NULL,
  `administrador_teatro_cedula` int DEFAULT NULL,
  `cliente_cedula` int DEFAULT NULL,
  `confiteria_id` int DEFAULT NULL,
  `pelicula_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK1c8iv4wcvnf8pobs05pmmqj1d` (`administrador_cedula`),
  UNIQUE KEY `UK8dpx3tv7kp5gory1p55elwju7` (`administrador_teatro_cedula`),
  UNIQUE KEY `UKd2wi5vg8wnfsdwpoql2p0avsy` (`cliente_cedula`),
  KEY `FKjqa0x4o7dm5ba7hg5g4vsg4jp` (`confiteria_id`),
  KEY `FKh4iru362xgagy60f59i8t7bmi` (`pelicula_id`),
  CONSTRAINT `FKe72pdort6ro4qx8bg98eceyoe` FOREIGN KEY (`administrador_teatro_cedula`) REFERENCES `administrador_teatro` (`cedula`),
  CONSTRAINT `FKh4iru362xgagy60f59i8t7bmi` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`),
  CONSTRAINT `FKjqa0x4o7dm5ba7hg5g4vsg4jp` FOREIGN KEY (`confiteria_id`) REFERENCES `confiteria` (`id`),
  CONSTRAINT `FKk9lbbjb73mkcr5woypekxxmxf` FOREIGN KEY (`cliente_cedula`) REFERENCES `cliente` (`cedula`),
  CONSTRAINT `FKpnw906vph9xoewl10tnovk8wd` FOREIGN KEY (`administrador_cedula`) REFERENCES `administrador` (`cedula`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pago` (
  `codigo` bigint NOT NULL AUTO_INCREMENT,
  `checkout_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `compra_codigo` int NOT NULL,
  `estado` enum('EN_VERIFICACION','EXPIRADA','FALLIDA','PAGADA','PENDIENTE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_actualizacion` datetime(6) NOT NULL,
  `fecha_creacion` datetime(6) NOT NULL,
  `idempotency_key` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `mercado_pago_id` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `monto_esperado` double NOT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `UK1vf1q5cjrb58op1kfn6pvviy9` (`compra_codigo`),
  UNIQUE KEY `UKs5us9wpandko5dvegbhfhkpru` (`idempotency_key`),
  UNIQUE KEY `UKq46jm32rs8fd11cpqdrwn9qms` (`mercado_pago_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pelicula` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `puntuacion` double NOT NULL,
  `restriccion_edad` int DEFAULT NULL,
  `sinopsis` text COLLATE utf8mb4_unicode_ci NOT NULL,
  `url_trailer` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `pelicula_chk_1` CHECK ((`puntuacion` <= 5)),
  CONSTRAINT `pelicula_chk_2` CHECK ((`restriccion_edad` <= 30))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pelicula_disposicion` (
  `estado_pelicula` enum('CARTELERA','ESTRENO','FUERA_CARTELERA','PENDIENTE','PREVENTA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_funcion_inicial` datetime(6) DEFAULT NULL,
  `ciudad_id` int NOT NULL,
  `pelicula_id` int NOT NULL,
  PRIMARY KEY (`ciudad_id`,`pelicula_id`),
  KEY `FKgkf1bvuumc8lqi40bk8svgajs` (`pelicula_id`),
  CONSTRAINT `FKgd0mg8svd16ktx5toq9jopc08` FOREIGN KEY (`ciudad_id`) REFERENCES `ciudad` (`id`),
  CONSTRAINT `FKgkf1bvuumc8lqi40bk8svgajs` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pelicula_generos` (
  `pelicula_id` int NOT NULL,
  `generos` tinyint DEFAULT NULL,
  KEY `FKitqm3jr9b93ws0cwkv546ds1h` (`pelicula_id`),
  CONSTRAINT `FKitqm3jr9b93ws0cwkv546ds1h` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`),
  CONSTRAINT `pelicula_generos_chk_1` CHECK ((`generos` between 0 and 22))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pelicula_repartos` (
  `pelicula_id` int NOT NULL,
  `repartos` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `repartos_key` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`pelicula_id`,`repartos_key`),
  CONSTRAINT `FK9t6ku3tqcbyuj2qdj893p7olr` FOREIGN KEY (`pelicula_id`) REFERENCES `pelicula` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `sala` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `tipo_sala` enum('DOS_DIMENSIONES','DX4','IMAX','TRES_DIMENSIONES','VIP','XD') COLLATE utf8mb4_unicode_ci NOT NULL,
  `distribucion_silla_id` int NOT NULL,
  `teatro_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKfutumpeuhqye05180l69bd3eu` (`distribucion_silla_id`),
  KEY `FK7q9gat9q0l07uayv3b92ipc7v` (`teatro_id`),
  CONSTRAINT `FK7q9gat9q0l07uayv3b92ipc7v` FOREIGN KEY (`teatro_id`) REFERENCES `teatro` (`id`),
  CONSTRAINT `FKfutumpeuhqye05180l69bd3eu` FOREIGN KEY (`distribucion_silla_id`) REFERENCES `distribucion_silla` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `sesion_refresh` (
  `codigo` bigint NOT NULL AUTO_INCREMENT,
  `cedula` int NOT NULL,
  `creado_en` datetime(6) NOT NULL,
  `expira_en` datetime(6) NOT NULL,
  `revocado` bit(1) NOT NULL,
  `tipo` enum('ADMINISTRADOR','ADMINISTRADOR_TEATRO','CLIENTE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `token_hash` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`codigo`),
  UNIQUE KEY `UKosa1dhxu4yoc25ivl1nobmuv2` (`token_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `teatro` (
  `id` int NOT NULL AUTO_INCREMENT,
  `direccion` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `telefono` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `administrador_teatro_cedula` int NOT NULL,
  `ciudad_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4nyk43indrmu8o5jsa6kyhf7h` (`administrador_teatro_cedula`),
  KEY `FKt0tqfhfq4wcdm8s38df5xng97` (`ciudad_id`),
  CONSTRAINT `FK4nyk43indrmu8o5jsa6kyhf7h` FOREIGN KEY (`administrador_teatro_cedula`) REFERENCES `administrador_teatro` (`cedula`),
  CONSTRAINT `FKt0tqfhfq4wcdm8s38df5xng97` FOREIGN KEY (`ciudad_id`) REFERENCES `ciudad` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS=1;
