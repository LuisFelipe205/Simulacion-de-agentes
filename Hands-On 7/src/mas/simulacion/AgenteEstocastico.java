package mas.simulacion;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class AgenteEstocastico extends Agent {

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Listo para recibir tareas de simulacion estocastica.");

        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                ACLMessage msg = receive();
                if (msg != null) {
                    if (msg.getPerformative() == ACLMessage.REQUEST) {
                        System.out.println("[" + getLocalName() + "] Solicitud recibida. Ejecutando Monte Carlo...");
                        String respuesta = ejecutarHitOrMiss(msg.getContent());

                        ACLMessage reply = msg.createReply();
                        reply.setPerformative(ACLMessage.INFORM);
                        reply.setContent(respuesta);
                        send(reply);
                    }
                } else {
                    block();
                }
            }
        });
    }

    private String ejecutarHitOrMiss(String contenido) {
        Map<String, String> params = new HashMap<>();
        for (String par : contenido.split("[;\\n\\r]+")) {
            if (par.contains("=")) {
                String[] kv = par.split("=", 2);
                params.put(kv[0].trim(), kv[1].trim());
            }
        }

        int n = Integer.parseInt(params.getOrDefault("N", "10000"));
        double tMin = Double.parseDouble(params.getOrDefault("t_min", "0.0"));
        double tMax = Double.parseDouble(params.getOrDefault("t_max", "10.0"));
        double pMax = Double.parseDouble(params.getOrDefault("P_max", "400.0"));

        Random rand = new Random();
        int aciertos = 0;

        for (int i = 0; i < n; i++) {
            double t = tMin + (tMax - tMin) * rand.nextDouble();
            double pAleatorio = pMax * rand.nextDouble();

            if (pAleatorio <= funcionPotenciaLLM(t, tMin, tMax, pMax)) {
                aciertos++;
            }
        }

        double areaCaja = (tMax - tMin) * pMax;
        double energiaTotalJoules = ((double) aciertos / n) * areaCaja;

        return String.format(
                "ENFOQUE: Simulacion Estocastica \n" +
                "Parametros: N = %d ensayos | t = [%.2f, %.2f] s | P_max = %.2f W\n" +
                "Aciertos bajo la curva: %d / %d\n" +
                "Energia Total Estimada: %.4f Joules",
                n, tMin, tMax, pMax, aciertos, n, energiaTotalJoules
        );
    }

    private double funcionPotenciaLLM(double t, double tMin, double tMax, double pMax) {
        double progreso = (t - tMin) / (tMax - tMin);
        return pMax * (0.20 + 0.80 * Math.sin(Math.PI * progreso));
    }
}