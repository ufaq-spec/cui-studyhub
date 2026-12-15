package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.util.Check;

/** Keeps the platform academic: blocks off-topic words and phone numbers (only Gmail is used for contact). */
public class ContentFilter {
    static final String[] BANNED = { "movie", "movies", "netflix", "cricket", "football", "pubg", "gaming", "gossip",
            "love", "dating", "crush", "girlfriend", "boyfriend", "party", "meme", "memes", "tiktok", "instagram", "snapchat",
            "hangout", "giveaway", "subscribe", "promo", "earn", "loan", "stupid", "idiot", "fool", "damn", "shit",
            "fuck", "bitch", "bastard" };

    public void requireClean(String text) {
        // turn everything that is not a letter or digit into a space, then check word by word
        String lower = text.toLowerCase();
        String letters = "";
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            letters += Character.isLetterOrDigit(c) ? c : ' ';
        }
        for (String word : letters.split(" ")) {
            for (String bad : BANNED) {
                Check.that(!word.equals(bad), "This platform is for academic use only. The word \"" + bad + "\" is not allowed.");
            }
        }
        Check.that(!hasPhoneNumber(text), "Please do not share phone numbers. Use Gmail addresses for contact.");
    }

    /** True if 10 or more digits come in a row (spaces, dashes and brackets between digits are ignored). */
    boolean hasPhoneNumber(String text) {
        int digits = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isDigit(c)) digits++;
            else if (c != ' ' && c != '-' && c != '(' && c != ')' && c != '+') digits = 0;
            if (digits >= 10) return true;
        }
        return false;
    }
}
