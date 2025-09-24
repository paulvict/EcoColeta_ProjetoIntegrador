package servidor;

import model.PontoDeColeta;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servidor do sistema EcoColeta.
 * Responsável por gerenciar os pontos de coleta e processar as requisições 
 * dos clientes via Sockets.
 * * Estrutura:
 * - Armazena dados em 'pontosDeColetaMap' (em memória).
 * - Usa ServerSocket para aceitar conexões.
 * - Cada conexão de cliente é tratada em um loop contínuo.
 */
public class ServidorEcoColeta {

    private static final int PORTA = 12345;
    // Armazenamento em memória (sem BD - atende a restrição )
    private static final Map<Long, PontoDeColeta> pontosDeColetaMap = new HashMap<>();
    // Contador para gerar IDs únicos automaticamente
    private static final AtomicLong idGenerator = new AtomicLong(0);

    public static void main(String[] args) {
        // Inicializa o servidor com alguns dados pré-cadastrados
        inicializarDados();
        
        System.out.println("--- Servidor EcoColeta Iniciado ---");
        System.out.println("Aguardando conexões na porta: " + PORTA);

        try (ServerSocket serverSocket = new ServerSocket(PORTA)) {
            while (true) {
                // Bloqueia e aguarda uma nova conexão de cliente
                Socket clientSocket = serverSocket.accept();
                System.out.println("\n[INFO] Cliente conectado: " + clientSocket.getInetAddress().getHostAddress());
                
                // Trata a comunicação com o cliente em um método separado
                tratarCliente(clientSocket);
            }
        } catch (IOException e) {
            System.err.println("Erro ao iniciar ou executar o servidor: " + e.getMessage());
        }
    }

    /**
     * Adiciona dados iniciais à lista de pontos de coleta.
     */
    private static void inicializarDados() {
        // Exemplo 1: Ponto que aceita todos os tipos
        adicionarPonto(new PontoDeColeta(
            idGenerator.incrementAndGet(), 
            "Ecoponto Central", 
            "Rua das Flores, 100", 
            Arrays.asList("PAPEL", "PLASTICO", "VIDRO", "METAL")
        ));
        
        // Exemplo 2: Ponto que aceita apenas vidro e papel
        adicionarPonto(new PontoDeColeta(
            idGenerator.incrementAndGet(), 
            "Estação de Reciclagem Bairro Sul", 
            "Av. dos Coqueiros, 55", 
            Arrays.asList("PAPEL", "VIDRO")
        ));

        System.out.println("[INFO] " + pontosDeColetaMap.size() + " pontos de coleta pré-cadastrados.");
    }
    
    /**
     * Adiciona ou atualiza um ponto no mapa.
     */
    private static void adicionarPonto(PontoDeColeta ponto) {
        pontosDeColetaMap.put(ponto.getId(), ponto);
    }

    /**
     * Lógica de comunicação e processamento das requisições do cliente.
     */
    private static void tratarCliente(Socket clientSocket) {
        try (
            // Streams de entrada/saída para comunicação de objetos (mais fácil para nós)
            ObjectOutputStream saida = new ObjectOutputStream(clientSocket.getOutputStream());
            ObjectInputStream entrada = new ObjectInputStream(clientSocket.getInputStream());
        ) {
            // Loop para processar múltiplas requisições do mesmo cliente
            String comando;
            while (clientSocket.isConnected() && (comando = (String) entrada.readObject()) != null) {
                System.out.println("[DEBUG] Comando recebido: " + comando);
                
                // Lógica para tratar os comandos
                if (comando.startsWith("BUSCAR_POR_RESIDUO:")) {
                    String residuo = comando.substring("BUSCAR_POR_RESIDUO:".length()).trim().toUpperCase();
                    List<PontoDeColeta> resultados = buscarPorResiduo(residuo);
                    saida.writeObject(resultados); // Envia a lista de resultados (ou lista vazia)
                
                } else if (comando.startsWith("CADASTRAR:")) {
                    // Simples verificação de "autenticação" para o Administrador (RNF-01)
                    if (validarAdmin((String) entrada.readObject())) { 
                        PontoDeColeta novoPonto = (PontoDeColeta) entrada.readObject();
                        // Gera um ID para o novo ponto (RF-02)
                        novoPonto.setId(idGenerator.incrementAndGet()); 
                        adicionarPonto(novoPonto);
                        saida.writeObject("SUCESSO: Ponto cadastrado com ID " + novoPonto.getId());
                    } else {
                        saida.writeObject("FALHA: Autenticação de Administrador inválida (RNF-01)");
                    }
                
                } else if (comando.startsWith("ATUALIZAR:")) {
                    // Simples verificação de "autenticação" para o Administrador (RNF-01)
                    if (validarAdmin((String) entrada.readObject())) { 
                        PontoDeColeta pontoAtualizado = (PontoDeColeta) entrada.readObject();
                        // Verifica se o ponto existe antes de atualizar (RF-03)
                        if (pontosDeColetaMap.containsKey(pontoAtualizado.getId())) {
                            adicionarPonto(pontoAtualizado); // O método 'adicionarPonto' também atualiza
                            saida.writeObject("SUCESSO: Ponto ID " + pontoAtualizado.getId() + " atualizado.");
                        } else {
                            saida.writeObject("FALHA: Ponto de coleta não encontrado para atualização.");
                        }
                    } else {
                        saida.writeObject("FALHA: Autenticação de Administrador inválida (RNF-01)");
                    }
                } else {
                    saida.writeObject("ERRO: Comando desconhecido.");
                }
            }
        } catch (EOFException e) {
            // O cliente fechou a conexão normalmente
            System.out.println("[INFO] Cliente desconectado.");
        } catch (Exception e) {
            System.err.println("Erro na comunicação com o cliente: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.err.println("Erro ao fechar o socket do cliente: " + e.getMessage());
            }
        }
    }

    /**
     * Lógica de busca de pontos por tipo de resíduo (RF-01 e RF-05).
     */
    private static List<PontoDeColeta> buscarPorResiduo(String residuo) {
        List<PontoDeColeta> resultados = new ArrayList<>();
        // Percorre todos os pontos cadastrados
        for (PontoDeColeta ponto : pontosDeColetaMap.values()) {
            // Verifica se a lista de resíduos aceitos contém o resíduo buscado
            if (ponto.getResiduosAceitos().contains(residuo)) {
                resultados.add(ponto);
            }
        }
        // Retorna a lista, que pode ser vazia (RF-05)
        return resultados;
    }
    
    /**
     * Simulação de Autenticação de Administrador (RNF-01).
     * Nota: Em um sistema real, isso envolveria senhas criptografadas e bancos de dados.
     */
    private static boolean validarAdmin(String token) {
        // Exemplo simples: 'admin123' é a "chave" de acesso
        return "admin123".equals(token);
    }
}