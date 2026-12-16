package fr.fraternity.reseau;

import com.badlogic.gdx.Gdx;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Connexion à un salon de diffusion Supabase Realtime (protocole Phoenix).
 * Les messages arrivent sur un autre thread : il faut les mettre en file d'attente
 * (voir EcranJeu) et ne jamais toucher à l'affichage depuis ce thread.
 */
public final class Salon {

    public interface Ecoute {
        void recu(String evenement, JsonObject charge);
        void connecte();
        void coupe(String raison);
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build();
    private final String topic;
    private Ecoute ecoute;
    private WebSocket ws;
    private int ref = 0;

    public Salon(String nomSalon, Ecoute ecoute) {
        this.topic = "realtime:fraternity-" + nomSalon.toLowerCase();
        this.ecoute = ecoute;
    }

    /** Change le destinataire des messages (le salon d'attente cède la place à l'écran de jeu). */
    public void setEcoute(Ecoute ecoute) {
        this.ecoute = ecoute;
    }

    public void connecter() {
        String adresse = Config.url.replaceFirst("^https://", "wss://").replaceFirst("/$", "")
            + "/realtime/v1/websocket?apikey=" + Config.anon + "&vsn=1.0.0";
        Request requete = new Request.Builder().url(adresse).build();
        ws = client.newWebSocket(requete, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket socket, Response reponse) {
                JsonObject config = new JsonObject();
                JsonObject diffusion = new JsonObject();
                diffusion.addProperty("self", false);     // on ne reçoit pas ses propres messages
                diffusion.addProperty("ack", false);
                config.add("broadcast", diffusion);
                JsonObject presence = new JsonObject();
                presence.addProperty("key", "");
                config.add("presence", presence);
                JsonObject charge = new JsonObject();
                charge.add("config", config);
                charge.addProperty("access_token", Config.anon);
                envoyerBrut(topic, "phx_join", charge);
                ecoute.connecte();
            }

            @Override
            public void onMessage(WebSocket socket, String texte) {
                try {
                    JsonObject m = JsonParser.parseString(texte).getAsJsonObject();
                    if (!"broadcast".equals(m.get("event").getAsString())) return;
                    JsonObject p = m.getAsJsonObject("payload");
                    ecoute.recu(p.get("event").getAsString(), p.getAsJsonObject("payload"));
                } catch (RuntimeException e) {
                    Gdx.app.log("Salon", "Message ignoré : " + e.getMessage());
                }
            }

            @Override
            public void onFailure(WebSocket socket, Throwable t, Response reponse) {
                ecoute.coupe(t.getMessage() == null ? "connexion perdue" : t.getMessage());
            }

            @Override
            public void onClosed(WebSocket socket, int code, String raison) {
                ecoute.coupe(raison);
            }
        });
    }

    /** Envoie un événement à tous les autres joueurs du salon. */
    public void envoyer(String evenement, JsonObject charge) {
        JsonObject inner = new JsonObject();
        inner.addProperty("type", "broadcast");
        inner.addProperty("event", evenement);
        inner.add("payload", charge);
        envoyerBrut(topic, "broadcast", inner);
    }

    /** À appeler environ toutes les 20 secondes pour garder la connexion ouverte. */
    public void battement() {
        envoyerBrut("phoenix", "heartbeat", new JsonObject());
    }

    public void fermer() {
        if (ws != null) ws.close(1000, "fin");
    }

    private void envoyerBrut(String sujet, String evenement, JsonObject charge) {
        if (ws == null) return;
        JsonObject m = new JsonObject();
        m.addProperty("topic", sujet);
        m.addProperty("event", evenement);
        m.add("payload", charge);
        m.addProperty("ref", String.valueOf(++ref));
        ws.send(m.toString());
    }
}
