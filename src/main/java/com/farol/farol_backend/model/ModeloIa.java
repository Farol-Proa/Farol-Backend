package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "modelos_ia", uniqueConstraints = {
        @UniqueConstraint(name = "uk_modelo_provedor", columnNames = {"provedor_id", "nome_modelo"})
})
public class ModeloIa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provedor_id", nullable = false)
    private ProvedorIa provedor;

    @Column(name = "nome_modelo", length = 150, nullable = false)
    private String nomeModelo;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public ModeloIa() {
    }

    public ModeloIa(ProvedorIa provedor, String nomeModelo) {
        this.provedor = provedor;
        this.nomeModelo = nomeModelo;
        this.ativo = true;
        this.criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ProvedorIa getProvedor() {
        return provedor;
    }

    public void setProvedor(ProvedorIa provedor) {
        this.provedor = provedor;
    }

    public String getNomeModelo() {
        return nomeModelo;
    }

    public void setNomeModelo(String nomeModelo) {
        this.nomeModelo = nomeModelo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ModeloIa that)) return false;
        return Objects.equals(id, that.id) || (nomeModelo != null && nomeModelo.equalsIgnoreCase(that.nomeModelo));
    }

    @Override
    public int hashCode() {
        return Objects.hash(id != null ? id : (nomeModelo != null ? nomeModelo.toLowerCase() : 0));
    }

    @Override
    public String toString() {
        return "ModeloIa{" +
                "id=" + id +
                ", nomeModelo='" + nomeModelo + '\'' +
                ", ativo=" + ativo +
                '}';
    }
}
