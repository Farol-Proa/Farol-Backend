package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.model.Tarefa;
import com.farol.farol_backend.repository.TarefaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class IntensivoService {

    public static final ZoneId TIMEZONE_SP = ZoneId.of("America/Sao_Paulo");

    private final TarefaRepository tarefaRepository;

    public IntensivoService(TarefaRepository tarefaRepository) {
        this.tarefaRepository = tarefaRepository;
    }

    @Transactional(readOnly = true)
    public IntensivoDTO calcularIntensivo(String email) {
        return calcularIntensivoParaData(email, LocalDate.now(TIMEZONE_SP));
    }

    @Transactional(readOnly = true)
    public IntensivoDTO calcularIntensivoParaData(String email, LocalDate hoje) {
        List<Tarefa> concluidas = tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email);

        Set<LocalDate> datasConcluidas = new HashSet<>();
        LocalDateTime ultimaAtividade = null;

        for (Tarefa t : concluidas) {
            if (t.getConcluidaEm() != null) {
                // Converte a data da conclusão da tarefa para o timezone de São Paulo
                LocalDate dia = t.getConcluidaEm().atZone(ZoneId.systemDefault())
                        .withZoneSameInstant(TIMEZONE_SP)
                        .toLocalDate();
                datasConcluidas.add(dia);

                if (ultimaAtividade == null || t.getConcluidaEm().isAfter(ultimaAtividade)) {
                    ultimaAtividade = t.getConcluidaEm();
                }
            }
        }

        boolean concluiuHoje = datasConcluidas.contains(hoje);

        // 1. Intensivo atual
        int intensivoAtual = 0;
        if (concluiuHoje) {
            LocalDate cursor = hoje;
            while (datasConcluidas.contains(cursor)) {
                intensivoAtual++;
                cursor = cursor.minusDays(1);
            }
        } else {
            // Se hoje ainda não concluiu, verifica se concluiu ontem para manter a sequência ativa
            LocalDate ontem = hoje.minusDays(1);
            if (datasConcluidas.contains(ontem)) {
                LocalDate cursor = ontem;
                while (datasConcluidas.contains(cursor)) {
                    intensivoAtual++;
                    cursor = cursor.minusDays(1);
                }
            } else {
                intensivoAtual = 0;
            }
        }

        // 2. Recorde pessoal (maior sequência histórica)
        int recordePessoal = calcularMaiorSequenciaHistorica(datasConcluidas);
        recordePessoal = Math.max(recordePessoal, intensivoAtual);

        // 3. Últimos 7 dias (terminando hoje)
        List<DiaHistoricoDTO> ultimos7Dias = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate dia = hoje.minusDays(i);
            boolean completou = datasConcluidas.contains(dia);
            boolean ehHoje = dia.equals(hoje);

            String status;
            if (completou) {
                status = "concluido";
            } else if (ehHoje) {
                status = "pendente_hoje";
            } else if (dia.isBefore(hoje)) {
                status = "perdido";
            } else {
                status = "futuro";
            }

            String abrev = obterAbreviacaoDia(dia.getDayOfWeek());
            ultimos7Dias.add(new DiaHistoricoDTO(dia, abrev, status, completou, ehHoje));
        }

        // 4. Nível de luz (0..5)
        int nivelLuz = calcularNivelLuz(intensivoAtual);

        // 5. Marcos de conquista
        List<MarcoConquistaDTO> marcos = List.of(
                new MarcoConquistaDTO(3, "Primeiro Impulso", "Você começou a iluminar sua jornada.", recordePessoal >= 3),
                new MarcoConquistaDTO(7, "Uma Semana de Foco", "Uma semana de constância mantendo seu farol aceso.", recordePessoal >= 7),
                new MarcoConquistaDTO(14, "Disciplina em Construção", "Sua rotina está se fortalecendo dia após dia.", recordePessoal >= 14),
                new MarcoConquistaDTO(30, "Farol Aceso", "Um mês inteiro de dedicação e foco.", recordePessoal >= 30),
                new MarcoConquistaDTO(60, "Navegador Persistente", "Sua luz está alcançando águas mais profundas.", recordePessoal >= 60),
                new MarcoConquistaDTO(100, "Jornada Extraordinária", "100 dias de compromisso com seus objetivos.", recordePessoal >= 100),
                new MarcoConquistaDTO(365, "Um Ano de Constância", "Um ano inteiro iluminando seu caminho.", recordePessoal >= 365)
        );

        // 6. Próximo marco
        MarcoProximoDTO proximoMarco = null;
        for (MarcoConquistaDTO m : marcos) {
            if (m.dias() > intensivoAtual) {
                proximoMarco = new MarcoProximoDTO(m.dias(), m.titulo(), m.descricao(), m.dias() - intensivoAtual);
                break;
            }
        }

        // 7. Mensagem motivacional
        MensagemMotivacionalDTO mensagem = gerarMensagem(intensivoAtual, concluiuHoje);

        return new IntensivoDTO(
                intensivoAtual,
                recordePessoal,
                concluiuHoje,
                ultimaAtividade,
                ultimos7Dias,
                nivelLuz,
                marcos,
                proximoMarco,
                mensagem
        );
    }

    public int calcularNivelLuz(int intensivo) {
        if (intensivo <= 0) return 0;
        if (intensivo <= 2) return 1;
        if (intensivo <= 6) return 2;
        if (intensivo <= 13) return 3;
        if (intensivo <= 29) return 4;
        return 5;
    }

    private int calcularMaiorSequenciaHistorica(Set<LocalDate> datas) {
        if (datas == null || datas.isEmpty()) return 0;

        List<LocalDate> ordenadas = new ArrayList<>(datas);
        Collections.sort(ordenadas);

        int maxStreak = 0;
        int current = 0;
        LocalDate anterior = null;

        for (LocalDate d : ordenadas) {
            if (anterior == null) {
                current = 1;
            } else if (d.equals(anterior.plusDays(1))) {
                current++;
            } else if (!d.equals(anterior)) {
                current = 1;
            }
            if (current > maxStreak) {
                maxStreak = current;
            }
            anterior = d;
        }

        return maxStreak;
    }

    private String obterAbreviacaoDia(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "SEG";
            case TUESDAY -> "TER";
            case WEDNESDAY -> "QUA";
            case THURSDAY -> "QUI";
            case FRIDAY -> "SEX";
            case SATURDAY -> "SÁB";
            case SUNDAY -> "DOM";
        };
    }

    private MensagemMotivacionalDTO gerarMensagem(int intensivo, boolean concluiuHoje) {
        if (intensivo == 0) {
            return new MensagemMotivacionalDTO(
                    "Toda jornada começa com um primeiro passo.",
                    "Conclua uma tarefa hoje para acender seu farol."
            );
        }

        if (concluiuHoje) {
            if (intensivo == 1) {
                return new MensagemMotivacionalDTO(
                        "Seu farol está aceso!",
                        "Você concluiu sua tarefa de hoje! Volte amanhã para manter sua luz acesa. ✨"
                );
            }
            if (intensivo == 2) {
                return new MensagemMotivacionalDTO(
                        "Dois dias seguidos iluminando o caminho!",
                        "Você concluiu sua tarefa de hoje e seu farol brilha mais forte."
                );
            }
            if (intensivo < 7) {
                return new MensagemMotivacionalDTO(
                        intensivo + " dias iluminando seu caminho!",
                        "Você está criando consistência, um dia de cada vez."
                );
            }
            if (intensivo < 14) {
                return new MensagemMotivacionalDTO(
                        "Uma semana inteira mantendo seu farol aceso!",
                        "Seu esforço diário está construindo um hábito admirável."
                );
            }
            if (intensivo < 30) {
                return new MensagemMotivacionalDTO(
                        "Sua constância está iluminando novos caminhos!",
                        "Você está mostrando que pequenos passos diários geram grandes mudanças."
                );
            }
            if (intensivo < 60) {
                return new MensagemMotivacionalDTO(
                        "Seu farol está brilhando intensamente!",
                        "Um mês de dedicação! Você está construindo algo extraordinário."
                );
            }
            if (intensivo < 100) {
                return new MensagemMotivacionalDTO(
                        "Você está iluminando caminhos cada vez mais longos!",
                        "Navegador persistente navegando com segurança e foco."
                );
            }
            if (intensivo < 365) {
                return new MensagemMotivacionalDTO(
                        "100 dias de constância!",
                        "Sua jornada é extraordinária e inspiradora."
                );
            }
            return new MensagemMotivacionalDTO(
                    "Um ano inteiro mantendo seu farol aceso!",
                    "Uma conquista lendária! Sua dedicação é um verdadeiro farol."
            );
        } else {
            return new MensagemMotivacionalDTO(
                    "Mantenha a luz do seu farol acesa!",
                    "Conclua uma tarefa hoje para manter sua sequência de " + intensivo + " dia(s)."
            );
        }
    }
}
