package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Evento;
import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.dto.ParticipanteRequestDTO;
import daw2a.gestioneventos.dto.ParticipanteResponseDTO;
import daw2a.gestioneventos.servicio.ParticipanteServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/participantes")
public class ParticipanteControlador {

    private final ParticipanteServicio participanteServicio;

    public ParticipanteControlador(ParticipanteServicio participanteServicio) {
        this.participanteServicio = participanteServicio;
    }

    @GetMapping
    public ResponseEntity<List<ParticipanteResponseDTO>> listar() {
        List<ParticipanteResponseDTO> participantes = participanteServicio.listarParticipantes().stream()
                .map(this::aDto)
                .toList();
        return ResponseEntity.ok(participantes);
    }

    @PostMapping
    public ResponseEntity<ParticipanteResponseDTO> crear(@Valid @RequestBody ParticipanteRequestDTO dto) {
        Participante nuevo = Participante.builder()
                .nombre(dto.getNombre())
                .usuario(dto.getUsuario())
                .contrasenia(dto.getContrasenia()) // el servicio la guarda con hash BCrypt
                .evento(Evento.builder().id(dto.getEventoId()).build())
                .build();
        Participante creado = participanteServicio.crearParticipante(nuevo);
        return ResponseEntity.status(HttpStatus.CREATED).body(aDto(creado));
    }

    private ParticipanteResponseDTO aDto(Participante p) {
        // getEvento() es un proxy o referencia: getId() no carga la entidad
        Long eventoId = p.getEvento() != null ? p.getEvento().getId() : null;
        return new ParticipanteResponseDTO(p.getId(), p.getNombre(), p.getUsuario(), eventoId);
    }
}
