package com.farol.farol_backend.dto;

public class DetalhesDecisaoMentorDTO {

    private boolean valido;
    private Long mentorId;
    private String nome;
    private String email;
    private String cargo;
    private String area;
    private String acao;
    private String statusAtual;
    private String mensagem;

    public DetalhesDecisaoMentorDTO() {
    }

    public DetalhesDecisaoMentorDTO(boolean valido, Long mentorId, String nome, String email,
                                    String cargo, String area, String acao, String statusAtual) {
        this.valido = valido;
        this.mentorId = mentorId;
        this.nome = nome;
        this.email = email;
        this.cargo = cargo;
        this.area = area;
        this.acao = acao;
        this.statusAtual = statusAtual;
    }

    public static DetalhesDecisaoMentorDTO invalido(String mensagem) {
        DetalhesDecisaoMentorDTO dto = new DetalhesDecisaoMentorDTO();
        dto.setValido(false);
        dto.setMensagem(mensagem);
        return dto;
    }

    public boolean isValido() {
        return valido;
    }

    public void setValido(boolean valido) {
        this.valido = valido;
    }

    public Long getMentorId() {
        return mentorId;
    }

    public void setMentorId(Long mentorId) {
        this.mentorId = mentorId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getAcao() {
        return acao;
    }

    public void setAcao(String acao) {
        this.acao = acao;
    }

    public String getStatusAtual() {
        return statusAtual;
    }

    public void setStatusAtual(String statusAtual) {
        this.statusAtual = statusAtual;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }
}
