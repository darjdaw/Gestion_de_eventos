package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Organizador;
import daw2a.gestioneventos.dto.OrganizadorRequestDTO;
import daw2a.gestioneventos.dto.OrganizadorResponseDTO;
import daw2a.gestioneventos.servicio.OrganizadorServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/api/v1/organizadores")
@RestController
public class OrganizadorControlador {

    private final OrganizadorServicio organizadorServicio;

    public OrganizadorControlador(OrganizadorServicio organizadorServicio) {
        this.organizadorServicio = organizadorServicio;
    }

    @GetMapping
    public ResponseEntity<List<OrganizadorResponseDTO>> listar() {
        List<OrganizadorResponseDTO> organizadores = organizadorServicio.listarOrganizadores().stream()
                .map(this::aDto)
                .toList();
        return ResponseEntity.ok(organizadores);
    }

    @PostMapping
    public ResponseEntity<OrganizadorResponseDTO> crear(@Valid @RequestBody OrganizadorRequestDTO dto) {
        Organizador creado = organizadorServicio.crearOrganizador(
                Organizador.builder().nombre(dto.getNombre()).build());
        return ResponseEntity.status(HttpStatus.CREATED).body(aDto(creado));
    }

    private OrganizadorResponseDTO aDto(Organizador o) {
        return new OrganizadorResponseDTO(o.getId(), o.getNombre());
    }
}
