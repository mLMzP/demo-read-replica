package com.example.demo.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DataSourceConfig {

    /** DataSource real contra la instancia PRIMARIA (lectura + escritura). */
    @Bean
    @ConfigurationProperties("app.datasource.primary")
    public DataSource primaryDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    /** DataSource real contra la REPLICA (solo lectura). */
    @Bean
    @ConfigurationProperties("app.datasource.replica")
    public DataSource replicaDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    /** El enrutador: elige primaria o replica en tiempo de ejecucion. */
    @Bean
    public DataSource routingDataSource(
            @Qualifier("primaryDataSource") DataSource primary,
            @Qualifier("replicaDataSource") DataSource replica) {

        RoutingDataSource routing = new RoutingDataSource();

        Map<Object, Object> targets = new HashMap<>();
        targets.put(DataSourceType.PRIMARY, primary);
        targets.put(DataSourceType.REPLICA, replica);

        routing.setTargetDataSources(targets);
        routing.setDefaultTargetDataSource(primary); // por defecto, primaria
        return routing;
    }

    /**
     * Este es el DataSource que ve JPA/Hibernate (@Primary).
     *
     * El LazyConnectionDataSourceProxy es IMPRESCINDIBLE, no es un adorno:
     * sin el, el gestor de transacciones pide la conexion fisica ANTES de
     * que Spring marque la transaccion como readOnly, y determineCurrentLookupKey()
     * leeria el flag a false -> todo iria a la primaria y la replica no se usaria.
     *
     * Con el proxy perezoso, la conexion real solo se solicita al ejecutar la
     * primera sentencia, momento en el que el flag readOnly ya esta establecido
     * y el enrutado funciona como esperamos.
     */
    @Primary
    @Bean
    public DataSource dataSource(@Qualifier("routingDataSource") DataSource routing) {
        return new LazyConnectionDataSourceProxy(routing);
    }
}
