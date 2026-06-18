import data_connect.Connector;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

public class Main {

    private static final String DATABASE_URL = "jdbc:mysql://localhost:3306/diary_of_emotions_tg_bot";
    private static final String DATABASE_NAME = "root";
    private static final String DATABASE_PASSWORD = "Tchepigo1!";

     public static void main(String[] args) throws TelegramApiException{
         Connector base = new Connector(DATABASE_URL, DATABASE_NAME, DATABASE_PASSWORD);

        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
        api.registerBot(new DiaryBot(base));
    }
}

