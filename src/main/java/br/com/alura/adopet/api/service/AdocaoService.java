package br.com.alura.adopet.api.service;

import br.com.alura.adopet.api.dto.AprovacaoAdocaoDTO;
import br.com.alura.adopet.api.dto.ReprovacaoAdocaoDTO;
import br.com.alura.adopet.api.dto.SolicitacaoAdocaoDTO;
import br.com.alura.adopet.api.exception.ValidacaoException;
import br.com.alura.adopet.api.model.Adocao;
import br.com.alura.adopet.api.model.Pet;
import br.com.alura.adopet.api.model.StatusAdocao;
import br.com.alura.adopet.api.model.Tutor;
import br.com.alura.adopet.api.repository.AdocaoRepository;
import br.com.alura.adopet.api.repository.PetRepository;
import br.com.alura.adopet.api.repository.TutorRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AdocaoService {

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private TutorRepository tutorRepository;

    @Autowired
    private AdocaoRepository adocaoRepository;


    @Autowired
    private EmailService emailService;


    public void solicitar(@Valid SolicitacaoAdocaoDTO adocaoDTO) {

        Pet pet = petRepository.getReferenceById(adocaoDTO.idPet());

        Tutor tutor = tutorRepository.getReferenceById(adocaoDTO.idTutor());


        if (pet.getAdotado() == true) {
            throw new ValidacaoException("Pet já foi adotado!");

        } else {
            List<Adocao> adocoes = adocaoRepository.findAll();
            for (Adocao a : adocoes) {
                if (a.getTutor() == tutor && a.getStatus() == StatusAdocao.AGUARDANDO_AVALIACAO) {
                    throw new ValidacaoException("Tutor já possui outra adoção aguardando avaliação!");

                }
            }
            for (Adocao a : adocoes) {
                if (a.getPet() == pet && a.getStatus() == StatusAdocao.AGUARDANDO_AVALIACAO) {
                    throw new ValidacaoException("Pet já está aguardando avaliação para ser adotado!");

                }
            }
            for (Adocao a : adocoes) {
                int contador = 0;
                if (a.getTutor() == tutor && a.getStatus() == StatusAdocao.APROVADO) {
                    contador = contador + 1;
                }
                if (contador == 5) {
                    throw new ValidacaoException("Tutor chegou ao limite máximo de 5 adoções!");

                }
            }
        }

        Adocao adocao = new Adocao();
        adocao.setPet(pet);
        adocao.setTutor(tutor);
        adocao.setData(LocalDateTime.now());
        adocao.setMotivo(adocaoDTO.motivo());
        adocao.setStatus(StatusAdocao.AGUARDANDO_AVALIACAO);

        adocaoRepository.save(adocao);

        String to = adocao.getPet().getAbrigo().getEmail();
        String subject = "Solicitação de Adoção";

        String message = "Olá " +adocao.getPet().getAbrigo().getNome() +
                "!\n\nUma solicitação de adoção foi registrada hoje para o pet: " +adocao.getPet().getNome() +
                ". \nFavor avaliar para aprovação ou reprovação.";


        emailService.enviarEmail(to, subject, message);
    }

    public void aprovar(@Valid AprovacaoAdocaoDTO aprovacaoDTO) {

        Adocao adocao = adocaoRepository.getReferenceById(aprovacaoDTO.idAdocao());
        adocao.setStatus(StatusAdocao.APROVADO);


        String to = adocao.getTutor().getEmail();
        String subject = "Adoção aprovada";

        String message = "Parabéns " +adocao.getTutor().getNome() +
                "!\n\nSua adoção do pet " +adocao.getPet().getNome() +
                ", solicitada em " +adocao.getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) +
                ", foi aprovada.\nFavor entrar em contato com o abrigo " +adocao.getPet().getAbrigo().getNome() +
                " para agendar a busca do seu pet.";

        emailService.enviarEmail(to, subject, message);
    }

    public void reprovar(@Valid ReprovacaoAdocaoDTO reprovacaoDTO) {

        Adocao adocao = adocaoRepository.getReferenceById(reprovacaoDTO.idAdocao());

        adocao.setStatus(StatusAdocao.REPROVADO);
        adocao.setJustificativaStatus(reprovacaoDTO.justificativa());
       

        String to = adocao.getTutor().getEmail();
        String subject = "Adoção reprovada";

        String message = "Olá " +adocao.getTutor().getNome() +
                "!\n\nInfelizmente sua adoção do pet " +adocao.getPet().getNome() +
                ", solicitada em " +adocao.getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) +
                ", foi reprovada pelo abrigo " +adocao.getPet().getAbrigo().getNome() +
                " com a seguinte justificativa: " +adocao.getJustificativaStatus();

        emailService.enviarEmail(to, subject, message);
    }
}
