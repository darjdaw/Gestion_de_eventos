package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ParticipanteServicio {
    private final ParticipanteRepo participanteRepo;
    private final PasswordEncoder passwordEncoder;

    public ParticipanteServicio(ParticipanteRepo participanteRepo, PasswordEncoder passwordEncoder) {
        this.participanteRepo = participanteRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Participante> listarParticipantes(){
        return participanteRepo.findAll();
    }

    public Participante obtenerPorId(Long id){
        return participanteRepo.findById(id).orElse(null);
    }

    public Participante crearParticipante(Participante participante){
        participante.setContrasenia(passwordEncoder.encode(participante.getContrasenia()));
        return participanteRepo.save(participante);
    }
}

