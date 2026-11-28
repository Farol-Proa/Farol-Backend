package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.QuizDTOs;
import com.farol.farol_backend.service.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class QuizController {
    private final QuizService service;

    public QuizController(QuizService service) { this.service = service; }

    @GetMapping("/etapas/{etapaId}/quizzes")
    public List<QuizDTOs.Lista> listar(@PathVariable Long etapaId, Authentication auth) {
        return service.listar(etapaId, auth.getName());
    }

    @GetMapping("/quizzes/{quizId}")
    public QuizDTOs.Detalhe buscar(@PathVariable Long quizId, Authentication auth) {
        return service.buscar(quizId, auth.getName());
    }

    @PostMapping("/quizzes/{quizId}/tentativas")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDTOs.Resultado enviar(@PathVariable Long quizId, @RequestBody QuizDTOs.EnviarTentativa request,
                                    Authentication auth) {
        return service.enviar(quizId, request, auth.getName());
    }

    @GetMapping("/quizzes/{quizId}/tentativas")
    public List<QuizDTOs.Historico> historico(@PathVariable Long quizId, Authentication auth) {
        return service.historico(quizId, auth.getName());
    }
}
