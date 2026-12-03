-- THREADS initial relational schema.
-- Generated from the verified MySQL 8.4.13 structure-only export.
-- This migration creates schema only; demo data is seeded separately.

CREATE TABLE `admins` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(150) NOT NULL,
  `name` varchar(100) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK47bvqemyk6vlm0w7crc3opdd4` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `customers` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(150) NOT NULL,
  `name` varchar(100) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKrfbvkrffamfql7cjmen8v976v` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `products` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `category` varchar(50) NOT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `image_url` varchar(2048) DEFAULT NULL,
  `name` varchar(150) NOT NULL,
  `price` decimal(12,2) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `carts` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `customer_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK88sv4i13lo80s74ox7rsb5a2c` (`customer_id`),
  CONSTRAINT `FK8ba3sryid5k8a9kidpkvqipyt` FOREIGN KEY (`customer_id`) REFERENCES `customers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `customer_fit_profiles` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `chest` decimal(5,2) NOT NULL,
  `fit_preference` enum('REGULAR','RELAXED','SLIM') NOT NULL,
  `height` decimal(5,2) NOT NULL,
  `inseam` decimal(5,2) NOT NULL,
  `shoulder` decimal(5,2) NOT NULL,
  `waist` decimal(5,2) NOT NULL,
  `weight` decimal(5,2) NOT NULL,
  `customer_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqp1cj8im9rsiu5v9j3lshcuqd` (`customer_id`),
  CONSTRAINT `FKb74plbc1h4o4sd81tg81pxil8` FOREIGN KEY (`customer_id`) REFERENCES `customers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `product_variants` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `size` varchar(10) NOT NULL,
  `sku` varchar(50) NOT NULL,
  `product_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK77toxmlgtvwq3ui177vrwmksd` (`product_id`,`size`),
  UNIQUE KEY `UKq935p2d1pbjm39n0063ghnfgn` (`sku`),
  CONSTRAINT `FKosqitn4s405cynmhb87lkvuau` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `inventory` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `available_quantity` int NOT NULL,
  `reorder_level` int NOT NULL,
  `reserved_quantity` int NOT NULL,
  `variant_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKjn3ly7nps8halki1rxcef6at7` (`variant_id`),
  CONSTRAINT `FK1kv7oe9920t5rlbgvtc1aoojq` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`),
  CONSTRAINT `inventory_chk_1` CHECK ((`available_quantity` >= 0)),
  CONSTRAINT `inventory_chk_2` CHECK ((`reorder_level` >= 0)),
  CONSTRAINT `inventory_chk_3` CHECK ((`reserved_quantity` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `cart_items` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `added_at` datetime(6) NOT NULL,
  `quantity` int NOT NULL,
  `cart_id` bigint NOT NULL,
  `variant_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnu5ubwpsshgdbogmqp78tg6ej` (`cart_id`,`variant_id`),
  KEY `FK5yyw1o0dor9gmxfra1dqvn4qa` (`variant_id`),
  CONSTRAINT `FK5yyw1o0dor9gmxfra1dqvn4qa` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`),
  CONSTRAINT `FKpcttvuq4mxppo8sxggjtn5i2c` FOREIGN KEY (`cart_id`) REFERENCES `carts` (`id`),
  CONSTRAINT `cart_items_chk_1` CHECK ((`quantity` >= 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `orders` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `shipping_address` varchar(500) NOT NULL,
  `status` enum('CANCELLED','CONFIRMED','DELIVERED','PAYMENT_EXPIRED','PENDING','SHIPPED') NOT NULL,
  `total_amount` decimal(12,2) NOT NULL,
  `customer_id` bigint NOT NULL,
  `contact_phone` varchar(15) NOT NULL,
  `payment_method` enum('CASHFREE','COD') NOT NULL,
  `payment_status` enum('FAILED','PAID','PENDING') NOT NULL,
  `order_number` varchar(19) NOT NULL,
  `cashfree_order_id` varchar(100) DEFAULT NULL,
  `cashfree_payment_session_id` varchar(500) DEFAULT NULL,
  `payment_expires_at` datetime(6) DEFAULT NULL,
  `delivery_confirmed_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_orders_order_number` (`order_number`),
  KEY `FKpxtb8awmi0dk6smoh2vp1litg` (`customer_id`),
  CONSTRAINT `FKpxtb8awmi0dk6smoh2vp1litg` FOREIGN KEY (`customer_id`) REFERENCES `customers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `order_items` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `product_name` varchar(150) NOT NULL,
  `quantity` int NOT NULL,
  `size` varchar(10) NOT NULL,
  `sku` varchar(50) NOT NULL,
  `unit_price` decimal(12,2) NOT NULL,
  `order_id` bigint NOT NULL,
  `variant_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKbioxgbv59vetrxe0ejfubep1w` (`order_id`),
  KEY `FKemq71edpbn9wsxnxncfn1algp` (`variant_id`),
  CONSTRAINT `FKbioxgbv59vetrxe0ejfubep1w` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKemq71edpbn9wsxnxncfn1algp` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`),
  CONSTRAINT `order_items_chk_1` CHECK ((`quantity` >= 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `payment_attempts` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `cf_payment_id` varchar(100) NOT NULL,
  `payment_status` varchar(30) NOT NULL,
  `payment_amount` decimal(12,2) DEFAULT NULL,
  `payment_currency` varchar(3) DEFAULT NULL,
  `payment_message` varchar(500) DEFAULT NULL,
  `is_captured` tinyint(1) DEFAULT NULL,
  `payment_time` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `reconciliation_required` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_attempts_cf_payment_id` (`cf_payment_id`),
  KEY `idx_payment_attempts_order_id` (`order_id`),
  CONSTRAINT `fk_payment_attempts_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `webhook_events` (
`id` bigint NOT NULL AUTO_INCREMENT,
  `idempotency_key` varchar(100) NOT NULL,
  `event_type` varchar(100) NOT NULL,
  `cf_payment_id` varchar(100) DEFAULT NULL,
  `processing_status` varchar(20) NOT NULL,
  `received_at` datetime(6) NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `processing_started_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_webhook_events_idempotency_key` (`idempotency_key`),
  KEY `idx_webhook_events_cf_payment_id` (`cf_payment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
