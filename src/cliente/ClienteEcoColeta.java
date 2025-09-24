package cliente;

import model.PontoDeColeta;
import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Cliente do sistema EcoColeta.
 * Responsável por conectar-se ao servidor e interagir com o usuário 
 * através de uma interface de linha de comando (CLI).
 */
public class ClienteEcoColeta {

    private static final String HOST = "localhost"; // O Servidor está na mesma máquina
    private static final int PORTA = 12345;
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("--- Cliente EcoColeta Iniciado ---");

        try (
            // Conecta-se ao Servidor
            Socket socket = new Socket(HOST, PORTA);
            // Streams de Entrada/Saída para trocar objetos
            ObjectOutputStream saida = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream());
        ) {
            System.out.println("[INFO] Conectado ao servidor com sucesso!");
            
            // Loop principal do menu (RNF-03 - Usabilidade)
            int opcao;
            do {
                exibirMenuPrincipal();
                opcao = lerOpcao();

                switch (opcao) {
                    case 1:
                        menuCidadao(saida, entrada);
                        break;
                    case 2:
                        menuAdmin(saida, entrada);
                        break;
                    case 0:
                        System.out.println("Encerrando o cliente. Até mais!");
                        break;
                    default:
                        System.out.println("Opção inválida. Tente novamente.");
                }
            } while (opcao != 0);

        } catch (ConnectException e) {
            System.err.println("ERRO: Não foi possível conectar ao servidor. Certifique-se de que o ServidorEcoColeta está em execução.");
        } catch (Exception e) {
            System.err.println("ERRO na comunicação com o servidor: " + e.getMessage());
            // e.printStackTrace(); // Para debug, se necessário
        }
    }

    private static int lerOpcao() {
        System.out.print("Escolha uma opção: ");
        if (scanner.hasNextInt()) {
            int opcao = scanner.nextInt();
            scanner.nextLine(); // Consome o \n
            return opcao;
        } else {
            scanner.nextLine(); // Consome a linha inválida
            return -1; // Retorna inválido
        }
    }

    private static void exibirMenuPrincipal() {
        System.out.println("\n===== Menu Principal =====");
        System.out.println("1. Cidadão (Consultar Pontos)");
        System.out.println("2. Administrador (Gerenciar Pontos)");
        System.out.println("0. Sair");
        System.out.println("==========================");
    }

    // --- Funcionalidades do Cidadão (Consulta) ---

    private static void menuCidadao(ObjectOutputStream saida, ObjectInputStream entrada) throws Exception {
        System.out.println("\n--- Módulo Cidadão: Consulta ---");
        System.out.println("Qual tipo de resíduo você deseja descartar?");
        System.out.println("[PAPEL, PLASTICO, VIDRO, METAL]");
        System.out.print("Digite o tipo: ");
        String residuo = scanner.nextLine().toUpperCase();

        // Envia o comando de busca (RF-01)
        saida.writeObject("BUSCAR_POR_RESIDUO: " + residuo);
        
        // Recebe a lista de resultados do servidor
        Object respostaObj = entrada.readObject();

        if (respostaObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<PontoDeColeta> resultados = (List<PontoDeColeta>) respostaObj;
            
            if (resultados.isEmpty()) {
                System.out.println("Nenhum ponto de coleta encontrado que aceite " + residuo + ". (RF-05)");
            } else {
                System.out.println("\n=== Pontos de Coleta Encontrados para " + residuo + " ===");
                for (PontoDeColeta ponto : resultados) {
                    System.out.println(ponto.toString()); // Usa o toString para formatar (RF-04)
                }
                System.out.println("=========================================================");
            }
        } else {
            System.err.println("ERRO DE RESPOSTA DO SERVIDOR: " + respostaObj);
        }
    }

    // --- Funcionalidades do Administrador (Gestão) ---

    private static void menuAdmin(ObjectOutputStream saida, ObjectInputStream entrada) throws Exception {
        System.out.print("\n--- Autenticação de Administrador (RNF-01) ---\nToken de Acesso: ");
        String token = scanner.nextLine();
        
        // Loop do menu de Administração
        int opcao;
        do {
            System.out.println("\n--- Menu Administrador ---");
            System.out.println("1. Cadastrar Novo Ponto (RF-02)");
            System.out.println("2. Atualizar Ponto Existente (RF-03)");
            System.out.println("0. Voltar ao Menu Principal");
            System.out.println("--------------------------");
            opcao = lerOpcao();

            switch (opcao) {
                case 1:
                    cadastrarPonto(saida, entrada, token);
                    break;
                case 2:
                    atualizarPonto(saida, entrada, token);
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opção inválida. Tente novamente.");
            }
        } while (opcao != 0);
    }

    private static void cadastrarPonto(ObjectOutputStream saida, ObjectInputStream entrada, String token) throws Exception {
        System.out.println("\n--- Cadastro de Novo Ponto (RF-02) ---");

        System.out.print("Nome do Ponto: ");
        String nome = scanner.nextLine();
        
        System.out.print("Endereço Completo: ");
        String endereco = scanner.nextLine();

        System.out.print("Resíduos aceitos (separados por vírgula, ex: PAPEL,VIDRO): ");
        String residuosStr = scanner.nextLine().toUpperCase().replaceAll(" ", "");
        List<String> residuos = Arrays.asList(residuosStr.split(","));
        
        // Cria um objeto PontoDeColeta (ID será preenchido pelo Servidor)
        PontoDeColeta novoPonto = new PontoDeColeta(null, nome, endereco, residuos);

        // Envia o comando, o token e o objeto para o servidor
        saida.writeObject("CADASTRAR:");
        saida.writeObject(token); 
        saida.writeObject(novoPonto);
        
        // Recebe e exibe a resposta do servidor
        String resposta = (String) entrada.readObject();
        System.out.println("[SERVIDOR] " + resposta);
    }

    private static void atualizarPonto(ObjectOutputStream saida, ObjectInputStream entrada, String token) throws Exception {
        System.out.println("\n--- Atualização de Ponto (RF-03) ---");

        System.out.print("ID do Ponto a ser atualizado: ");
        Long id = scanner.nextLong();
        scanner.nextLine(); // Consome o \n
        
        System.out.print("Novo Nome do Ponto (deixe em branco para não alterar): ");
        String nome = scanner.nextLine();
        
        System.out.print("Novo Endereço Completo (deixe em branco para não alterar): ");
        String endereco = scanner.nextLine();

        System.out.print("Novos Resíduos aceitos (separados por vírgula, ex: METAL,PLASTICO). Deixe em branco para não alterar: ");
        String residuosStr = scanner.nextLine().toUpperCase().replaceAll(" ", "");
        List<String> residuos = residuosStr.isEmpty() ? Collections.emptyList() : Arrays.asList(residuosStr.split(","));
        
        // Para simplificar, neste exemplo criaremos um novo objeto PontoDeColeta
        // com o ID, e o servidor fará o 'merge' ou substituição.
        // Como o nosso servidor só faz a substituição, vamos garantir que o objeto está completo:
        // *Em um sistema real, você buscaria o objeto primeiro e atualizaria os campos modificados.*
        System.out.println("[AVISO] Para o nosso protótipo, você deve fornecer *todos* os dados para o ponto ID " + id + ".");
        System.out.print("Nome Completo: ");
        nome = scanner.nextLine();
        System.out.print("Endereço Completo: ");
        endereco = scanner.nextLine();
        System.out.print("Lista COMPLETA de resíduos (ex: PAPEL,VIDRO): ");
        residuosStr = scanner.nextLine().toUpperCase().replaceAll(" ", "");
        residuos = Arrays.asList(residuosStr.split(","));
        
        PontoDeColeta pontoAtualizado = new PontoDeColeta(id, nome, endereco, residuos);

        // Envia o comando, o token e o objeto para o servidor
        saida.writeObject("ATUALIZAR:");
        saida.writeObject(token); 
        saida.writeObject(pontoAtualizado);
        
        // Recebe e exibe a resposta do servidor
        String resposta = (String) entrada.readObject();
        System.out.println("[SERVIDOR] " + resposta);
    }
}