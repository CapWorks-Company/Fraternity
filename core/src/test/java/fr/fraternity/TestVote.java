package fr.fraternity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import fr.fraternity.logic.Vote;

/** Tests du vote de réunion. À lancer avec javac puis java. */
public final class TestVote {

    static int echecs = 0, reussis = 0;

    static void verifier(boolean ok, String quoi) {
        if (ok) reussis++;
        else { echecs++; System.out.println("ÉCHEC : " + quoi); }
    }

    public static void main(String[] args) {
        Set<String> vivants = Set.of("a", "b", "c", "d");

        Map<String, String> v = new HashMap<>();
        v.put("a", "b"); v.put("b", "b"); v.put("c", "b"); v.put("d", "a");
        verifier("b".equals(Vote.depouiller(v, vivants)), "majorité simple : b éjecté");

        v = new HashMap<>();
        v.put("a", "b"); v.put("c", "d");
        verifier(Vote.depouiller(v, vivants) == null, "égalité : personne");

        v = new HashMap<>();
        v.put("a", Vote.PASSER); v.put("b", Vote.PASSER); v.put("c", "d");
        verifier(Vote.depouiller(v, vivants) == null, "majorité de passer : personne");

        v = new HashMap<>();
        v.put("x", "b"); v.put("y", "b"); v.put("a", "c");
        verifier("c".equals(Vote.depouiller(v, vivants)), "votes de morts ignorés : seul vote vivant compte");

        v = new HashMap<>();
        v.put("a", "zombie"); v.put("b", "zombie"); v.put("c", "d");
        verifier("d".equals(Vote.depouiller(v, vivants)), "vote pour un mort ignoré");

        v = new HashMap<>();
        verifier(Vote.depouiller(v, vivants) == null, "aucun vote : personne");

        System.out.println(reussis + " tests réussis, " + echecs + " échec(s)");
        if (echecs > 0) System.exit(1);
    }
}
