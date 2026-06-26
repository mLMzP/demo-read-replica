package com.example.demo.web;

import com.example.demo.domain.Producto;
import com.example.demo.service.ProductoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    /** POST -> escribe en la PRIMARIA. Body: {"nombre": "..."} */
    @PostMapping
    public Producto crear(@RequestBody Map<String, String> body) {
        return service.crear(body.get("nombre"));
    }

    /** GET -> lee de la REPLICA. */
    @GetMapping
    public List<Producto> listar() {
        return service.listar();
    }

    /** GET por id desde la REPLICA (puede ir con lag). */
    @GetMapping("/{id}/replica")
    public ResponseEntity<Producto> desdeReplica(@PathVariable Long id) {
        return service.buscarEnReplica(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** GET por id desde la PRIMARIA (lectura consistente). */
    @GetMapping("/{id}/primaria")
    public ResponseEntity<Producto> desdePrimaria(@PathVariable Long id) {
        return service.buscarEnPrimaria(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
