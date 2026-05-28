package common;

/**
 * Protocole texte ligne par ligne. Champs séparés par '|'.
 *
 * Client -> Serveur:
 *   C_SIGNUP|nom|prenom|password
 *   C_LOGIN|nom|password
 *   C_CREATE|courseName|trackId      (1,2,3)
 *   C_JOIN|code
 *   C_READY                          (invité signale qu'il est prêt)
 *   C_START                          (créateur lance la 1ère course)
 *   C_PLAY_AGAIN                     (créateur relance une nouvelle manche)
 *   C_INPUT|left|right                (booléens 0/1)
 *   C_LEAVE                          (quitter la course / room)
 *   C_QUIT
 *
 * Serveur -> Client:
 *   S_AUTH_OK|id|nom|score
 *   S_AUTH_ERR|message
 *   S_CREATED|code|courseName|trackId           (host crée -> écran Room)
 *   S_JOINED|code|courseName|trackId|hostName   (guest rejoint -> écran Room)
 *   S_JOIN_ERR|message
 *   S_LOBBY|hostName|guestName|guestReady       (état de la room)
 *   S_COUNTDOWN|n         (3,2,1,0=GO)
 *   S_STATE|trackId|lap1|lap2|x1|y1|a1|x2|y2|a2|name1|name2
 *   S_END|winnerName|score1|score2              (manche terminée, room conservée)
 *   S_HOST_LEFT|message                         (l'hôte a quitté -> retour lobby principal)
 *   S_INFO|message
 */
public final class Protocol {
    public static final String SEP = "\\|";
    public static final char SEPC = '|';
    private Protocol() {}
}
