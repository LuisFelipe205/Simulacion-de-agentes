package mas.simulacion;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import java.util.HashMap;
import java.util.Map;

public class AgentePredictivo extends Agent {

    @Override
    protected void setup() {
        System.out.println("[" + getLocalName() + "] Listo para recibir tareas de analisis predictivo.");

        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                ACLMessage msg = receive();
                if (msg != null) {
                    if (msg.getPerformative() == ACLMessage.REQUEST) {
                        System.out.println("[" + getLocalName() + "] Solicitud recibida. Procesando modelo...");
                        String respuesta = procesarRegresion(msg.getContent());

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

    private String procesarRegresion(String contenido) {
        Map<String, String> params = new HashMap<>();
        for (String par : contenido.split("[;\\n\\r]+")) {
            if (par.contains("=")) {
                String[] kv = par.split("=", 2);
                params.put(kv[0].trim(), kv[1].trim());
            }
        }

        double[] y = parsearVector(params.get("Y"));
        int n = y.length;
        StringBuilder sb = new StringBuilder();

        if (params.containsKey("grado")) {
            int grado = Integer.parseInt(params.get("grado"));
            double[] x = parsearVector(params.get("X"));
            double[][] matrizX = new double[n][grado + 1];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j <= grado; j++) {
                    matrizX[i][j] = Math.pow(x[i], j);
                }
            }
            double[] beta = resolverMinimosCuadrados(matrizX, y);

            sb.append("ENFOQUE: Regresion Polinomial (PR - Grado ").append(grado).append(")\n");
            sb.append("Ecuacion: y = ").append(String.format("%.4f", beta[0]));
            for (int j = 1; j <= grado; j++) {
                sb.append(String.format(" + (%.4f * X^%d)", beta[j], j));
            }
            sb.append("\n\n5 Predicciones:\n");

            double maxX = x[n - 1];
            double paso = (n > 1) ? (x[1] - x[0]) : 1.0;
            for (int p = 1; p <= 5; p++) {
                double xNuevo = maxX + p * paso;
                double yPred = 0;
                for (int j = 0; j <= grado; j++) {
                    yPred += beta[j] * Math.pow(xNuevo, j);
                }
                sb.append(String.format("  %d) Para X = %.2f -> Y_pred = %.4f\n", p, xNuevo, yPred));
            }

        } else if (params.containsKey("X1") && params.containsKey("X2")) {
            double[] x1 = parsearVector(params.get("X1"));
            double[] x2 = parsearVector(params.get("X2"));
            double[][] matrizX = new double[n][3];
            for (int i = 0; i < n; i++) {
                matrizX[i][0] = 1.0;
                matrizX[i][1] = x1[i];
                matrizX[i][2] = x2[i];
            }
            double[] beta = resolverMinimosCuadrados(matrizX, y);

            sb.append("ENFOQUE: Regresion Lineal Multiple (MLR)\n");
            sb.append(String.format("Ecuacion: y = %.4f + (%.4f * X1) + (%.4f * X2)\n\n",
                    beta[0], beta[1], beta[2]));
            sb.append("5 Predicciones:\n");

            double step1 = (n > 1) ? (x1[1] - x1[0]) : 1.0;
            double step2 = (n > 1) ? (x2[1] - x2[0]) : 10.0;
            for (int p = 1; p <= 5; p++) {
                double nx1 = x1[n - 1] + p * step1;
                double nx2 = x2[n - 1] + p * step2;
                double yPred = beta[0] + beta[1] * nx1 + beta[2] * nx2;
                sb.append(String.format("  %d) Para X1 = %.2f, X2 = %.2f -> Y_pred = %.4f\n",
                        p, nx1, nx2, yPred));
            }

        } else {
            double[] x = parsearVector(params.get("X"));
            double[][] matrizX = new double[n][2];
            for (int i = 0; i < n; i++) {
                matrizX[i][0] = 1.0;
                matrizX[i][1] = x[i];
            }
            double[] beta = resolverMinimosCuadrados(matrizX, y);

            sb.append("ENFOQUE: Regresion Lineal Simple (SLR)\n");
            sb.append(String.format("Ecuacion: y = %.4f + (%.4f * X)\n\n", beta[0], beta[1]));
            sb.append("5 Predicciones:\n");

            double paso = (n > 1) ? (x[1] - x[0]) : 1.0;
            for (int p = 1; p <= 5; p++) {
                double xNuevo = x[n - 1] + p * paso;
                double yPred = beta[0] + beta[1] * xNuevo;
                sb.append(String.format("  %d) Para X = %.2f -> Y_pred = %.4f\n", p, xNuevo, yPred));
            }
        }

        return sb.toString();
    }

    private double[] parsearVector(String str) {
        String[] partes = str.split(",");
        double[] res = new double[partes.length];
        for (int i = 0; i < partes.length; i++) {
            res[i] = Double.parseDouble(partes[i].trim());
        }
        return res;
    }

    private double[] resolverMinimosCuadrados(double[][] X, double[] Y) {
        int n = X.length;
        int k = X[0].length;
        double[][] XtX = new double[k][k];
        double[] XtY = new double[k];

        for (int i = 0; i < k; i++) {
            for (int j = 0; j < k; j++) {
                for (int r = 0; r < n; r++) {
                    XtX[i][j] += X[r][i] * X[r][j];
                }
            }
            for (int r = 0; r < n; r++) {
                XtY[i] += X[r][i] * Y[r];
            }
        }

        for (int p = 0; p < k; p++) {
            int max = p;
            for (int i = p + 1; i < k; i++) {
                if (Math.abs(XtX[i][p]) > Math.abs(XtX[max][p])) max = i;
            }
            double[] temp = XtX[p]; XtX[p] = XtX[max]; XtX[max] = temp;
            double t = XtY[p]; XtY[p] = XtY[max]; XtY[max] = t;

            for (int i = p + 1; i < k; i++) {
                double alpha = XtX[i][p] / XtX[p][p];
                XtY[i] -= alpha * XtY[p];
                for (int j = p; j < k; j++) {
                    XtX[i][j] -= alpha * XtX[p][j];
                }
            }
        }

        double[] beta = new double[k];
        for (int i = k - 1; i >= 0; i--) {
            double sum = 0.0;
            for (int j = i + 1; j < k; j++) {
                sum += XtX[i][j] * beta[j];
            }
            beta[i] = (XtY[i] - sum) / XtX[i][i];
        }
        return beta;
    }
}