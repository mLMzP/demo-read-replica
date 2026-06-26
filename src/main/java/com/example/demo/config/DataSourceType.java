package com.example.demo.config;

/**
 * Claves que identifican cada destino del enrutado.
 * Son los "lookup keys" que usa AbstractRoutingDataSource.
 */
public enum DataSourceType {
    PRIMARY,
    REPLICA
}
