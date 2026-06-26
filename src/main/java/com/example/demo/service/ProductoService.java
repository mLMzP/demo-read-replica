package com.example.demo.service;

import com.example.demo.domain.Producto;
import com.example.demo.repo.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {

    private final ProductoRepository repo;

    public ProductoService(ProductoRepository repo) {
        this.repo = repo;
    }

    /**
     * Escritura -> PRIMARIA.
     * @Transactional sin readOnly equivale a readOnly = false.
     */
    @Transactional
    public Producto crear(String nombre) {
        return repo.save(new Producto(nombre));
    }

    /**
     * Lectura normal -> REPLICA.
     * El readOnly = true es lo unico que hace falta para que el enrutador
     * mande esta consulta a la replica.
     */
    @Transactional(readOnly = true)
    public List<Producto> listar() {
        return repo.findAll();
    }

    /**
     * Lectura normal -> REPLICA. Puede devolver datos con un pequeno retardo
     * respecto a la primaria (lag de replicacion). Aceptable para catalogo.
     */
    @Transactional(readOnly = true)
    public Optional<Producto> buscarEnReplica(Long id) {
        return repo.findById(id);
    }

    /**
     * Lectura consistente -> PRIMARIA.
     * Cuando necesitas ver tu propia escritura recien hecha (read-your-own-write),
     * fuerzas la primaria simplemente leyendo dentro de una transaccion de
     * escritura (readOnly = false, el valor por defecto).
     */
    @Transactional
    public Optional<Producto> buscarEnPrimaria(Long id) {
        return repo.findById(id);
    }
}
