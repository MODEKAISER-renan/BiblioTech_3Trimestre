import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class TelaLivros extends JFrame {

    private final LivroDAO dao = new LivroDAO();

    private final DefaultTableModel modelo;
    private final JTable tabela;

    private final JTextField campoId =
        new JTextField(8);

    private final JLabel status =
        new JLabel("Pronto.");
    
    private ImageIcon carregarMiniatura(
        String caminho) {

    if (caminho == null || caminho.isBlank()) {
        return null;
    }

    java.io.File arquivo =
        new java.io.File(caminho);

    if (!arquivo.isFile()) {
        return null;
    }

    try {

        java.awt.image.BufferedImage imagem =
            javax.imageio.ImageIO.read(arquivo);

        if (imagem == null) {
            return null;
        }

        Image reduzida = imagem.getScaledInstance(
            55, 75, Image.SCALE_SMOOTH
        );

        return new ImageIcon(reduzida);

    } catch (java.io.IOException e) {
        return null;
    }
    }

    public TelaLivros() {

        setTitle("BiblioTech - Consulta de Livros");
        setSize(850, 450);
        setLocationRelativeTo(null);

        setDefaultCloseOperation(
            JFrame.DISPOSE_ON_CLOSE
        );

        setLayout(new BorderLayout(8, 8));

        modelo = new DefaultTableModel(
            new Object[]{
                "ID", "Capa", "Título", "Autor", "Ano"
            }, 0
        ) {
            @Override
            public boolean isCellEditable(
                int linha, int coluna) {
                return false;
            }
        };

        tabela = new JTable(modelo);

        add(
            new JScrollPane(tabela),
            BorderLayout.CENTER
        );

        JPanel controles = new JPanel(
            new FlowLayout(FlowLayout.LEFT)
        );

        JButton atualizar =
            new JButton("Atualizar listagem");

        JButton buscar =
            new JButton("Buscar por ID");

        JButton mostrarTodos =
            new JButton("Mostrar todos");

        JButton botaoConsultar =
        new JButton("Consultar livros");

        botaoConsultar.addActionListener(e -> {
        new TelaLivros().setVisible(true);
        });

        JButton botaoCapa = new JButton("Selecionar capa");
        controles.add(botaoCapa);
        botaoCapa.addActionListener(e -> selecionarCapa());

        JButton botaoBuscarTitulo =
        new JButton("Buscar por título");
        controles.add(new JLabel("Título:"));
        controles.add(campoTitulo);
        controles.add(botaoBuscarTitulo);
        botaoBuscarTitulo.addActionListener(e -> buscarPorTitulo());

        controles.add(new JLabel("ID do livro:"));
        controles.add(campoId);
        controles.add(buscar);
        controles.add(atualizar);
        controles.add(mostrarTodos);

        add(controles, BorderLayout.NORTH);
        add(status, BorderLayout.SOUTH);

        atualizar.addActionListener(
            e -> carregarLivros()
        );

        mostrarTodos.addActionListener(
            e -> carregarLivros()
        );

        buscar.addActionListener(
            e -> buscarLivro()
        );

        carregarLivros();
    }

    private void carregarLivros() {
        try {
            List<Livro> livros =
                dao.listarLivros();

            modelo.setRowCount(0);

            for (Livro livro : livros) {
                adicionarLinha(livro);
            }

            status.setText(
                "Livros encontrados: " + livros.size()
            );

        } catch (PersistenciaException e) {

            status.setText(
                "Erro ao consultar o banco."
            );

            System.err.println(e.getMessage());
            e.printStackTrace();

            JOptionPane.showMessageDialog(
                this,
                "Não foi possível carregar os livros. " +
                "Verifique a conexão com o MariaDB.",
                "Erro de conexão",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void buscarLivro() {

        String texto = campoId.getText().trim();

        int id;

        try {
            id = Integer.parseInt(texto);

            if (id <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(
                this,
                "Informe um ID inteiro positivo.",
                "Entrada inválida",
                JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        Livro livro = dao.buscarLivroPorId(id);

        modelo.setRowCount(0);

        if (livro == null) {

            status.setText(
                "Nenhum livro encontrado para o ID " + id
            );

            JOptionPane.showMessageDialog(
                this,
                "Livro não encontrado."
            );

        } else {

            adicionarLinha(livro);

            status.setText(
                "Livro encontrado: " + livro.getTitulo()
            );
        }
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new TelaLivros().setVisible(true);
        });
    }

    private void buscarPorTitulo() {

    String titulo =
        campoTitulo.getText().trim();

    if (titulo.isEmpty()) {

        JOptionPane.showMessageDialog(
            this,
            "Informe o título do livro.",
            "Campo obrigatório",
            JOptionPane.WARNING_MESSAGE
        );

        return;
    }

    List<Livro> livros =
        dao.buscarLivrosPorTitulo(titulo);

    modelo.setRowCount(0);

    for (Livro livro : livros) {
        adicionarLinha(livro);
    }

    status.setText(
        "Livros encontrados: " +
        livros.size()
    );

    if (livros.isEmpty()) {

        JOptionPane.showMessageDialog(
            this,
            "Nenhum livro encontrado."
        );
    }
    }

    private void selecionarCapa() {

    int linha = tabela.getSelectedRow();

    if (linha == -1) {
        JOptionPane.showMessageDialog(
            this,
            "Selecione um livro na tabela."
        );
        return;
    }

    int linhaModelo =
        tabela.convertRowIndexToModel(linha);

    int id = (int) modelo.getValueAt(
        linhaModelo, 0
    );

    JFileChooser seletor = new JFileChooser();

    seletor.setDialogTitle(
        "Selecione a capa do livro"
    );

    seletor.setFileFilter(
        new javax.swing.filechooser.FileNameExtensionFilter(
            "Imagens JPG e PNG", "jpg", "jpeg", "png"
        )
    );

    if (seletor.showOpenDialog(this)
            != JFileChooser.APPROVE_OPTION) {
        return;
    }

    java.nio.file.Path destino = null;

    try {

        destino = java.nio.file.Path.of(
            ImagemLivro.salvar(
                seletor.getSelectedFile().toPath(),
                id
            )
        );

        boolean atualizado =
            dao.atualizarCapa(
                id, destino.toString().replace('\\', '/')
            );

        if (!atualizado) {

            java.nio.file.Files.deleteIfExists(destino);

            JOptionPane.showMessageDialog(
                this,
                "Não foi possível atualizar o livro."
            );

            return;
        }

        carregarLivros();

        JOptionPane.showMessageDialog(
            this,
            "Capa salva com sucesso!"
        );

    } catch (Exception ex) {

        if (destino != null) {
            try {
                java.nio.file.Files.deleteIfExists(destino);
            } catch (java.io.IOException ignorado) {
            }
        }

        JOptionPane.showMessageDialog(
            this,
            "Erro ao salvar capa: " +
            ex.getMessage()
        );
    }
    }

}