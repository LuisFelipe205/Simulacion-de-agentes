package mas.simulacion;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import javax.swing.JOptionPane;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AgenteInterfaz extends Agent {

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Iniciado. Esperando entrada de datos...");

        addBehaviour(new OneShotBehaviour() {
            @Override
            public void action() {
                try {
                    Thread.sleep(1000);
                    String datosCrudos = obtenerDatosEntrada();

                    if (datosCrudos == null || datosCrudos.trim().isEmpty()) {
                        System.out.println("[" + getLocalName() + "] No se ingresaron datos. Finalizando.");
                        return;
                    }

                    Map<String, String> parametros = parsearDatos(datosCrudos);
                    String agenteDestino = inferirAgenteEspecialista(parametros);

                    if (agenteDestino == null) {
                        JOptionPane.showMessageDialog(null,
                                "Formato no reconocido. Asegurate de incluir (X, Y) o (N).",
                                "Error de Inferencia", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    System.out.println("[" + getLocalName() + "] Enfoque inferido -> Delegando a: " + agenteDestino);

                    ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
                    msg.addReceiver(new AID(agenteDestino, AID.ISLOCALNAME));
                    msg.setContent(datosCrudos);
                    send(msg);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                ACLMessage reply = receive();
                if (reply != null) {
                    if (reply.getPerformative() == ACLMessage.INFORM) {
                        String resultado = reply.getContent();
                        System.out.println("\n Resultados ");
                        System.out.println("Remitente: " + reply.getSender().getLocalName());
                        System.out.println(resultado);

                        JOptionPane.showMessageDialog(null, resultado,
                                "Resultado Final - " + reply.getSender().getLocalName(),
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                } else {
                    block();
                }
            }
        });
    }

    private String obtenerDatosEntrada() throws Exception {
        String[] opciones = {"Ingresar por Dialogo (JOptionPane)", "Leer archivo datos.properties"};
        int seleccion = JOptionPane.showOptionDialog(null,
                "Selecciona el metodo de entrada para la simulacion:",
                "Hands-on 7 - Agente Interfaz",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, opciones, opciones[0]);

        if (seleccion == 1) {
            File archivo = new File("datos.properties");
            if (!archivo.exists()) {
                JOptionPane.showMessageDialog(null, "No se encontro 'datos.properties' en la raiz del proyecto.");
                return null;
            }
            List<String> lineas = Files.readAllLines(archivo.toPath());
            StringBuilder sb = new StringBuilder();
            for (String linea : lineas) {
                linea = linea.trim();
                if (!linea.isEmpty() && !linea.startsWith("#")) {
                    sb.append(linea).append(";");
                }
            }
            return sb.toString();
        } else if (seleccion == 0) {
            return JOptionPane.showInputDialog(null,
                    "Ingresa los pares clave=valor separados por punto y coma (;)\n" +
                    "Ej. SLR: X=1,2,3,4,5; Y=2.1,3.9,6.2,8.0,10.1\n" +
                    "Ej. Estocastico: N=10000; t_min=0.0; t_max=10.0; P_max=400.0",
                    "Entrada de Datos", JOptionPane.PLAIN_MESSAGE);
        }
        return null;
    }

    private Map<String, String> parsearDatos(String entrada) {
        Map<String, String> map = new HashMap<>();
        String[] pares = entrada.split("[;\\n\\r]+");
        for (String par : pares) {
            if (par.contains("=")) {
                String[] kv = par.split("=", 2);
                map.put(kv[0].trim(), kv[1].trim());
            }
        }
        return map;
    }

    private String inferirAgenteEspecialista(Map<String, String> params) {
        boolean tieneY = params.containsKey("Y");
        boolean tieneX = params.containsKey("X") || params.containsKey("X1");
        boolean tieneN = params.containsKey("N");

        if (tieneX && tieneY) {
            return "AgentePredictivo";
        } else if (tieneN && !tieneY) {
            return "AgenteEstocastico";
        }
        return null;
    }
}