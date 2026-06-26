# Demo: enrutado primaria / réplica con `AbstractRoutingDataSource`

Esqueleto mínimo para ver cómo se reparte la carga: las **escrituras** van a la
primaria y las **lecturas** se descargan en una réplica de solo lectura, sin tocar
el código de negocio. La decisión la toma el flag `readOnly` de `@Transactional`.

## Las tres piezas del patrón

1. **`RoutingDataSource`** (extiende `AbstractRoutingDataSource`).
   En cada conexión decide destino: transacción `readOnly` → réplica; si no → primaria.

2. **`DataSourceConfig`**. Construye los dos `DataSource` reales (primaria y réplica),
   los mete en el enrutador y expone como `@Primary` un `LazyConnectionDataSourceProxy`
   que envuelve al enrutador.

3. **El proxy perezoso es obligatorio.** Sin él, la conexión se pide antes de que Spring
   marque la transacción como `readOnly`, el enrutador lee el flag a `false` y todo
   acabaría yendo a la primaria. El proxy retrasa la conexión real hasta la primera
   sentencia, cuando el flag ya está puesto.

## Cómo se decide la ruta

| Método de servicio | Anotación | Instancia |
|---|---|---|
| `crear(...)` | `@Transactional` | Primaria |
| `listar()` | `@Transactional(readOnly = true)` | Réplica |
| `buscarEnReplica(id)` | `@Transactional(readOnly = true)` | Réplica |
| `buscarEnPrimaria(id)` | `@Transactional` | Primaria (lectura consistente) |

## Arrancar

```bash
docker compose up -d        # primaria en :5432, réplica en :5433
mvn spring-boot:run
```

## Probar

```bash
# Escribe (primaria)
curl -X POST localhost:8080/api/productos \
     -H 'Content-Type: application/json' -d '{"nombre":"teclado"}'

# Lee (réplica)
curl localhost:8080/api/productos

# Mismo id desde réplica vs primaria
curl localhost:8080/api/productos/1/replica
curl localhost:8080/api/productos/1/primaria
```

En los logs verás `>> ruta de datos: PRIMARY` o `REPLICA` en cada llamada: esa línea
es la prueba de que el enrutado funciona.

## Ver el lag de replicación (read-your-own-write)

Para forzar que se note el retardo: para la réplica un momento, escribe en la primaria
y lee enseguida de la réplica — devolverá 404 hasta que la réplica se ponga al día,
mientras que `/primaria` lo ve al instante.

```bash
docker compose pause replica
ID=$(curl -s -X POST localhost:8080/api/productos \
     -H 'Content-Type: application/json' -d '{"nombre":"fugaz"}' | sed 's/.*"id":\([0-9]*\).*/\1/')
curl -i localhost:8080/api/productos/$ID/replica    # 404: aún no replicado
curl -i localhost:8080/api/productos/$ID/primaria   # 200: la primaria sí lo tiene
docker compose unpause replica
```

## Notas para producción

- `ddl-auto: update` es solo para el demo. Usa migraciones (Flyway/Liquibase) contra la primaria.
- Si tienes varias réplicas, amplía el enrutador con varias claves y reparte (round-robin).
- Para lecturas que toleran lag (catálogo) la réplica es ideal; para las que necesitan
  frescura, enruta a primaria como en `buscarEnPrimaria`.
