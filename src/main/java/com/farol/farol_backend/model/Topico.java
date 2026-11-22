package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "topicos", uniqueConstraints = @UniqueConstraint(name = "uk_topicos_etapa_chave", columnNames = {"etapa_id", "chave"}))
public class Topico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "etapa_id", nullable = false)
    private Etapa etapa;
    @Column(nullable = false, length = 36)
    private String chave;
    @Column(nullable = false, length = 180)
    private String titulo;
    @Column(columnDefinition = "TEXT")
    private String descricao;
    @Column(nullable = false)
    private Boolean obrigatorio = true;
    @Column(nullable = false)
    private Boolean concluido = false;
    @Column(nullable = false)
    private Integer ordem = 0;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Topico() {}
    public Topico(Etapa etapa, String chave, String titulo, String descricao, boolean obrigatorio, int ordem) {
        this.etapa=etapa; this.chave=chave; this.titulo=titulo; this.descricao=descricao; this.obrigatorio=obrigatorio; this.ordem=ordem;
    }
    public Long getId(){return id;} public Etapa getEtapa(){return etapa;} public String getChave(){return chave;}
    public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;} public String getDescricao(){return descricao;}
    public void setDescricao(String v){descricao=v;} public Boolean getObrigatorio(){return obrigatorio;} public void setObrigatorio(Boolean v){obrigatorio=v;}
    public Boolean getConcluido(){return concluido;} public void setConcluido(Boolean v){concluido=v;} public Integer getOrdem(){return ordem;} public void setOrdem(Integer v){ordem=v;}
    @PrePersist void aoCriar(){criadoEm=LocalDateTime.now(); atualizadoEm=criadoEm;}
    @PreUpdate void aoAtualizar(){atualizadoEm=LocalDateTime.now();}
}
