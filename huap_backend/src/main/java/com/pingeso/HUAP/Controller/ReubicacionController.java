package com.pingeso.HUAP.Controller;

import com.pingeso.HUAP.Entity.ReubicacionEntity;
import com.pingeso.HUAP.Service.ReubicacionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Bandeja de reubicaciones (RF3). Las escrituras quedan restringidas a
 * ADMINISTRADOR/JEFATURA/SUBROGANTE vía SecurityConfig (service-admin paths).
 */
@RestController
@RequestMapping("/api/v2/reubicaciones")
public class ReubicacionController {

    private final ReubicacionService reubicacionService;

    public ReubicacionController(ReubicacionService reubicacionService) {
        this.reubicacionService = reubicacionService;
    }

    // Lista las reubicaciones de un servicio, opcionalmente filtradas por estado
    // (PENDIENTE | RESUELTA | DESCARTADA).
    @GetMapping
    public ResponseEntity<?> listar(@RequestParam Long servicioId,
                                    @RequestParam(required = false) String estado) {
        try {
            ReubicacionEntity.Estado e = (estado != null && !estado.isBlank())
                    ? ReubicacionEntity.Estado.valueOf(estado.trim().toUpperCase())
                    : null;
            return ResponseEntity.ok(reubicacionService.listarPorServicio(servicioId, e));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", "Estado inválido: " + estado));
        }
    }

    // Resuelve asignando al desplazado un turno VACANTE. Body: { "idTurno": 123 }
    @PutMapping("/{id}/resolver")
    public ResponseEntity<?> resolver(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            Object idTurno = payload.get("idTurno");
            if (idTurno == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Debe indicar idTurno (turno vacante)."));
            }
            return ResponseEntity.ok(reubicacionService.resolver(id, Long.valueOf(idTurno.toString())));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // Descarta la reubicación. Body opcional: { "nota": "..." }
    @PutMapping("/{id}/descartar")
    public ResponseEntity<?> descartar(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, Object> payload) {
        try {
            String nota = payload != null && payload.get("nota") != null ? payload.get("nota").toString() : null;
            return ResponseEntity.ok(reubicacionService.descartar(id, nota));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
