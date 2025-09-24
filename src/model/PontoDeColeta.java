package model;

import java.io.Serializable;
import java.util.List;

/**
 * Classe de modelo que representa um Ponto de Coleta Seletiva.
 * Implementa Serializable para que objetos possam ser enviados
 * entre o Cliente e o Servidor através de Sockets.
 * * Atributos:
 * - id: Identificador único do ponto (usaremos um Long simples).
 * - nome: Nome do ponto (ex: 'Caixa d'Água da Praça Central').
 * - endereco: Localização do ponto.
 * - residuosAceitos: Lista de Strings que indica quais resíduos o ponto aceita 
 * (ex: "PAPEL", "PLASTICO", "VIDRO", "METAL").
 */
public class PontoDeColeta implements Serializable {

    // Identificador de serialização para garantir compatibilidade entre versões
    private static final long serialVersionUID = 1L; 

    private Long id;
    private String nome;
    private String endereco;
    private List<String> residuosAceitos;

    // Construtor
    public PontoDeColeta(Long id, String nome, String endereco, List<String> residuosAceitos) {
        this.id = id;
        this.nome = nome;
        this.endereco = endereco;
        this.residuosAceitos = residuosAceitos;
    }

    // --- Getters e Setters (Métodos de acesso e modificação) ---
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public List<String> getResiduosAceitos() {
        return residuosAceitos;
    }

    public void setResiduosAceitos(List<String> residuosAceitos) {
        this.residuosAceitos = residuosAceitos;
    }
    
    // Método utilitário para facilitar a exibição dos dados no Cliente (RF-04)
    @Override
    public String toString() {
        return "ID: " + id + 
               " | Nome: " + nome + 
               " | Endereço: " + endereco + 
               " | Resíduos Aceitos: " + String.join(", ", residuosAceitos);
    }
}