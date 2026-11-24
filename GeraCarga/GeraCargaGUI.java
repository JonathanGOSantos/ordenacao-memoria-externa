import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public class GeraCargaGUI {

    String[] labels = new String[]{"Nome Arquivo", "Quantidade URLs", "Média Profundidade",
        "Variância Profundidade", "Média Popularidade", "Variância Popularidade"};
    String[] defaults = new String[]{"", "5", "3", "1", "100", "30"};
    JTextField[] fields = new JTextField[labels.length];
    JProgressBar progressBar;
    JButton gerarBtn;
    JFrame frame;

    public GeraCargaGUI() {
        frame = new JFrame("Gerador de Carga do TP das fitas");
        Box painelHorizontal = Box.createHorizontalBox();
        frame.setContentPane(painelHorizontal);
        Box painelPrincipal = Box.createVerticalBox();
        painelHorizontal.add(Box.createHorizontalStrut(8));
        painelHorizontal.add(painelPrincipal);
        painelHorizontal.add(Box.createHorizontalStrut(8));

        painelPrincipal.add(Box.createVerticalStrut(8));

        Box formulario = Box.createVerticalBox();
        painelPrincipal.add(formulario);
        
        for (int i = 0; i < fields.length; i++) {
            fields[i] = new JTextField();
            fields[i].setText(defaults[i]);
            Box campoArquivo = Box.createVerticalBox();
            campoArquivo.add(new JLabel(labels[i]));
            campoArquivo.add(fields[i]);
            formulario.add(campoArquivo);
            formulario.add(Box.createVerticalStrut(6));
        }

        progressBar = new JProgressBar(0, 100);
        painelPrincipal.add(progressBar);
        painelPrincipal.add(Box.createVerticalStrut(6));

        gerarBtn = new JButton("Gerar");
        gerarBtn.addActionListener(e -> gerar());
        painelPrincipal.add(gerarBtn);
        painelPrincipal.add(Box.createVerticalStrut(8));

        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public void gerar() {
        final String nomeArquivo = fields[0].getText();
        final int[] params = new int[5];
        try {
            for (int i = 0; i < params.length; i++)
                params[i] = Integer.valueOf(fields[i+1].getText());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame, "Informe um valor inteiro positivo.\nErro: " + e.getMessage());
            return;
        }

        SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
            public Void doInBackground() throws Exception {
                GeraCarga.Observador observador = new GeraCarga.Observador() {
                    public void gerou(int urlNo) {
                        setProgress(100 * urlNo / params[0]);
                    }
                };

                GeraCarga geraCarga = new GeraCarga(nomeArquivo, params[0],
                params[1], params[2], params[3], params[4], observador);

                geraCarga.gerarTodas();
                return null;
            }

            public void done() {
                habilitarControles(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(frame, "Arquivo gerado: " + nomeArquivo);
                } catch (Exception e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(frame, "Ocorreu um erro:\n\n" + e.getMessage());
                }
            }
        };

        worker.addPropertyChangeListener(new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent evt) {
                if ("progress".equals(evt.getPropertyName()))
                    progressBar.setValue((Integer) evt.getNewValue());
            }            
        });

        habilitarControles(false);
        worker.execute();
    }

    public void habilitarControles(boolean habilitar) {
        for (int i = 0; i < fields.length; i++)
            fields[i].setEditable(habilitar);
        gerarBtn.setEnabled(habilitar);
    }

    public static void main(String... args) {
        new GeraCargaGUI();
    }
}