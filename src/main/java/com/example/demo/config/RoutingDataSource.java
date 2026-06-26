package com.example.demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * El corazon del patron.
 *
 * En cada peticion de conexion, Spring llama a determineCurrentLookupKey()
 * para decidir a que DataSource real ir. Aqui la decision es automatica:
 *
 *   - Si la transaccion actual es de solo lectura  -> REPLICA
 *   - En cualquier otro caso (escritura)           -> PRIMARY
 *
 * El flag de solo lectura lo pone Spring cuando anotas el metodo con
 * @Transactional(readOnly = true). No hace falta ninguna anotacion propia
 * ni tocar el codigo de negocio: basta con marcar bien las transacciones.
 */
public class RoutingDataSource extends AbstractRoutingDataSource {

    private static final Logger log = LoggerFactory.getLogger(RoutingDataSource.class);

    @Override
    protected Object determineCurrentLookupKey() {
        DataSourceType target = TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                ? DataSourceType.REPLICA
                : DataSourceType.PRIMARY;

        // Solo para el demo: asi ves en los logs a que instancia va cada consulta.
        log.info(">> ruta de datos: {}", target);
        return target;
    }
}
