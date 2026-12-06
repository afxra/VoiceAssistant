package com.voiceassistant.app;

public class VoiceCommandProcessor {

    public enum CommandType {
        CALL, PLAY_MUSIC, PLAY_SPECIFIC, STOP_MUSIC, OPEN_APP, CLOSE_APP, UNKNOWN
    }

    public static class Command {
        public CommandType type;
        public String argument; // نام مخاطب، موزیک، یا اپ

        public Command(CommandType type, String argument) {
            this.type = type;
            this.argument = argument;
        }
    }

    public static Command parse(String input) {
        if (input == null || input.isEmpty()) {
            return new Command(CommandType.UNKNOWN, "");
        }

        String text = input.toLowerCase().trim();

        // تماس
        if (text.startsWith("call ")) {
            String name = text.substring(5).trim();
            return new Command(CommandType.CALL, name);
        }

        // توقف موزیک
        if (text.equals("stop music") || text.equals("stop") || text.equals("pause music")) {
            return new Command(CommandType.STOP_MUSIC, "");
        }

        // پلی موزیک خاص
        if (text.startsWith("play ") && !text.equals("play music")) {
            String song = text.substring(5).trim();
            return new Command(CommandType.PLAY_SPECIFIC, song);
        }

        // پلی موزیک عمومی
        if (text.equals("play music") || text.equals("play")) {
            return new Command(CommandType.PLAY_MUSIC, "");
        }

        // باز کردن اپ
        if (text.startsWith("open ")) {
            String appName = text.substring(5).trim();
            return new Command(CommandType.OPEN_APP, appName);
        }

        // بستن اپ
        if (text.startsWith("close ")) {
            String appName = text.substring(6).trim();
            return new Command(CommandType.CLOSE_APP, appName);
        }

        return new Command(CommandType.UNKNOWN, text);
    }
}
