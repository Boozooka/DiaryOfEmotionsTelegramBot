import data_connect.Connector;
import data_connect.Emotion;
import data_connect.User;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.*;

public class DiaryBot extends TelegramLongPollingBot {

    private final String BOT_TOKEN = "7356873761:AAHMIF8Vzfav1RSROsBH3hp6sDlAKu12Dgk";
    private final String BOT_USERNAME = "DiaryEmotionsBot";
    private Calendar calendar;
    private String whiteHeartEmot = "\uFE0F\uD83E\uDD0D";

    private Connector base;

    public DiaryBot(Connector base){
        super();
        this.base = base;
        this.calendar = new GregorianCalendar();
    }

    @Override
    public String getBotToken() {
        return BOT_TOKEN;
    }

    @Override
    public String getBotUsername() {
        return BOT_USERNAME;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().getText().equals("/start")){
            try {
                Long currentUserId = update.getMessage().getFrom().getId();

                if (!base.isExistForUserId(currentUserId)){
                    String userName = update.getMessage().getFrom().getUserName();

                    User newUser = new User(currentUserId, userName);

                    base.registerUser(newUser);
                }

                SendMessage startMessage = createStartMenuMessage(update);
                execute(startMessage);
            } catch (TelegramApiException ex){
                ex.printStackTrace();
            }
        } else if (update.hasMessage() && update.getMessage().getText().equals("/return")){
            try {
                SendMessage sendMessage = createStartMenuMessage(update);
                sendMessage.setText("Я всё ещё к вашим услугам ;)");

                execute(sendMessage);
            } catch (TelegramApiException ex){
                ex.printStackTrace();
            }
        } else if (update.hasMessage()){
            Long currentUserId = update.getMessage().getFrom().getId();
            User currentUser = base.findUserById(currentUserId);

            if (base.lastEmotionIsWaitingDescription(currentUser)){
                String description = update.getMessage().getText();
                base.setDescriptionOnLastUsersEmotion(currentUser, description);
                try {
                    SendMessage sendMessage = createFinalMessage(update, true);

                    execute(sendMessage);
                } catch (TelegramApiException ex){
                    ex.printStackTrace();
                }
            }

        } else if (update.hasCallbackQuery()){
            User currentUser = base.findUserById(update.getCallbackQuery().getFrom().getId());

            String command = update.getCallbackQuery().getData();

            switch (command){
                case "tellNewEmotions" :
                    try {
                        SendMessage sendMessage = createListOfEmotionsMessage(update);

                        execute(sendMessage);
                    } catch (TelegramApiException ex){
                        ex.printStackTrace();
                    }
                    break;
                case "viewEmotionStatistics" :
                    try {
                        SendMessage sendMessage = createChoiceStatisticMessage(update);
                        execute(sendMessage);
                    } catch (TelegramApiException ex){
                        ex.printStackTrace();
                    }
                    break;
                case "showRecords" :
                    try {
                        SendMessage sendMessage = createShowRecordsMessage(update);
                        execute(sendMessage);
                    } catch (TelegramApiException ex){
                        ex.printStackTrace();
                    }
                    break;
            }
            if (command.endsWith("EMOTION")){
                try {
                    String emotion = command.replace("EMOTION", "");
                    SendMessage choiceDescriptionMessage = createChoiceDescriptionMessage(update, emotion);

                    execute(choiceDescriptionMessage);
                } catch (TelegramApiException ex){
                    ex.printStackTrace();
                }
            } else if (command.endsWith("STAT")) {
                String period = command.replace("STAT", "");
                List<Emotion> emotions = base.getUserEmotionsFromDate(currentUser, period);

                SendMessage sendMessage = createStatisticMessage(emotions, update);

                try {
                    execute(sendMessage);
                } catch (TelegramApiException ex) {
                    ex.printStackTrace();
                }
            } else if (command.endsWith("SHOWREC")) {
                String period = command.replace("SHOWREC", "");
                List<Emotion> emotions = base.getUserEmotionsFromDate(currentUser, period);

                SendMessage sendMessage = createRecordsMessage(emotions, update);

                try {
                    execute(sendMessage);
                } catch (TelegramApiException ex) {
                    ex.printStackTrace();
                }
            } else if (command.startsWith("yes")){
                String emotionString = command.replace("yes", "");
                Emotion emotion = new Emotion(currentUser.getUserId(), getCurrentDate(), emotionString, true);
                base.addEmotion(currentUser, emotion);
                try {
                    SendMessage sendMessage = createEnterDescriptionMessage(update);

                    execute(sendMessage);
                } catch (TelegramApiException ex){
                    ex.printStackTrace();
                }
                //TODO
            } else if (command.startsWith("no")){
                String emotionString = command.replace("no", "");
                Emotion emotion = new Emotion(currentUser.getUserId(), getCurrentDate(), emotionString, false);
                base.addEmotion(currentUser, emotion);

                try {
                    SendMessage sendMessage = createFinalMessage(update, false);

                    execute(sendMessage);
                } catch (TelegramApiException ex){
                    ex.printStackTrace();
                }

                //TODO
            }
        }
    }

    private SendMessage createRecordsMessage (List<Emotion> emotions, Update update){
        Long chatId = update.getCallbackQuery().getMessage().getChatId();
        SendMessage result = new SendMessage();

        String text = "Вот твои записи за выбранный период: \n\n";

        for (int i = emotions.size() - 1; i >= 0; i--){
            Emotion currentEmotion = emotions.get(i);
            String increase = "";

            increase += currentEmotion.getDate() + " - " + currentEmotion.getValueEmotion() + "\n";

            String description = currentEmotion.hasDescription() ? currentEmotion.getDescription() : "Нету";

            increase += "Описание получения эмоции: " + description + "\n\n";

            text += increase;
        }

        text += "(Для продолжения в меню (слева-снизу) тыкни 'Продолжить...')";

        result.setText(text);
        result.setChatId(chatId.toString());

        return result;
    }

    private SendMessage createShowRecordsMessage (Update update){
        Long chatId = update.getCallbackQuery().getMessage().getChatId();
        InlineKeyboardMarkup keyboard = createChoiceShowRecordsPeriodKeyboard();

        SendMessage result = new SendMessage();

        result.setText("За какой период ты хочешь получить записи?");
        result.setChatId(chatId.toString());
        result.setReplyMarkup(keyboard);

        return result;
    }

    private InlineKeyboardMarkup createChoiceShowRecordsPeriodKeyboard() {
        InlineKeyboardMarkup result = new InlineKeyboardMarkup();

        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();
        String[] statisticArray = { "1 день", "3 Дня", "1 Неделя", "2 Недели", "1 Месяц", "6 месяцев", "1 Год",
                "За всё время",};

        for (int i = 0; i < statisticArray.length; i++){
            List<InlineKeyboardButton> currentLine = new ArrayList<>();

            InlineKeyboardButton button = new InlineKeyboardButton();
            button.setText(statisticArray[i]);
            button.setCallbackData(statisticArray[i] + "SHOWREC");

            currentLine.add(button);

            keyboard.add(currentLine);
        }

        result.setKeyboard(keyboard);

        return result;
    }

    private SendMessage createStatisticMessage (List<Emotion> emotions, Update update){
        Long chatId = update.getCallbackQuery().getMessage().getChat().getId();

        String text = "Вот статистика эмоций, которые ты испытал за выбранный период: \n";
        Map<String, Integer> countedEmotions =  countEmotionsFromList(emotions);

        for (Map.Entry<String, Integer> entry : countedEmotions.entrySet()){
            text += entry.getKey() + " - " +
                    countStrPercentFromAll(entry.getValue(), emotions.size()) + "%\n";
        }

        text += "\n(Для продолжения в меню (слева-снизу) тыкни 'Продолжить...')";

        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId.toString());
        sendMessage.setText(text);

        return sendMessage;
    }

    private String countStrPercentFromAll (Integer part, Integer all){
        Double percents = part.doubleValue() / (all.doubleValue() / 100);
        String result = String.format("%.1f", percents);

        return result;
    }

    private Map<String, Integer> countEmotionsFromList (List<Emotion> emotions){
        Map<String, Integer> result = new HashMap<>();

        for(int i = 0; i < emotions.size(); i++){
            Emotion currentEmotion = emotions.get(i);
            String emotionsStr = currentEmotion.getValueEmotion();

            if (!result.containsKey(emotionsStr)){
                result.put(emotionsStr, 1);
            } else {
                Integer oldCount = result.get(emotionsStr);
                result.put(emotionsStr, oldCount + 1);
            }
        }

        return result;
    }

    private SendMessage createStartMenuMessage (Update update){
        Long chatId = update.getMessage().getChatId();
        final String text = "Привет! Тебя приветствует бот \"Дневник эмоций\". " +
                "Я могу помочь понять, какие эмоции " +
                "ты испытываешь больше всего." +
                " Для начала нашей работы ты можешь ознакомиться с моими возможностями." +
                " Меня ещё дорабатывают, но я уверен, что смогу как-нибудь помочь тебе " + whiteHeartEmot;
        InlineKeyboardMarkup keyboard = createStartMenuKeyboard();

        SendMessage result = new SendMessage();
        result.setText(text);
        result.setChatId(chatId.toString());
        result.setReplyMarkup(keyboard);

        return result;
    }

    private SendMessage createListOfEmotionsMessage (Update update){
        Long chatId = update.getCallbackQuery().getMessage().getChat().getId();
        final String text = "Вот список эмоций, которые существуют, выбирай :3 \n(Чем правее в таблице, тем ярче эмоция)";
        InlineKeyboardMarkup keyboard = createListOfEmotionsKeyboard();

        SendMessage result = new SendMessage();
        result.setChatId(chatId.toString());
        result.setText(text);
        result.setReplyMarkup(keyboard);

        return result;
    }

    private InlineKeyboardMarkup createListOfEmotionsKeyboard (){
        InlineKeyboardMarkup result = new InlineKeyboardMarkup();

        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();

        String[] emotionArray = {"Безмятежноть", "Радость", "Восторг", "Принятие", "Доверие", "Восхищение",
                "Тревога", "Страх", "Ужас", "Возбуждение", "Удивлеение", "Изумление", "Печаль", "Грусть",
                "Горе", "Скука", "Неудовольствие", "Отрицание", "Досада", "Злость", "Гнев", "Интерес",
                "Ожидание", "Настороженность"};

        for (int i = 0; i < 8; i++){
            List<InlineKeyboardButton> currentLine = new ArrayList<>();

            for (int j = 0; j < 3; j++){
                InlineKeyboardButton currentButton = new InlineKeyboardButton();

                int currentEmotionIndex = j + (3 * i);

                currentButton.setText(emotionArray[currentEmotionIndex]);
                currentButton.setCallbackData(emotionArray[currentEmotionIndex] + "EMOTION");

                currentLine.add(currentButton);
            }

            keyboard.add(currentLine);
        }
        result.setKeyboard(keyboard);

        return result;
    }

    private InlineKeyboardMarkup createStartMenuKeyboard (){
        InlineKeyboardMarkup result = new InlineKeyboardMarkup();

        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();

        List<InlineKeyboardButton> line1 = new ArrayList<>();
        List<InlineKeyboardButton> line2 = new ArrayList<>();
        List<InlineKeyboardButton> line3 = new ArrayList<>();

        InlineKeyboardButton tellNewEmotionsButton = new InlineKeyboardButton();
        tellNewEmotionsButton.setText("Рассказать мне, какую эмоцию ты испытал");
        tellNewEmotionsButton.setCallbackData("tellNewEmotions");

        InlineKeyboardButton viewEmotionStatisticsButton = new InlineKeyboardButton();
        viewEmotionStatisticsButton.setText("Статистика эмоций за определённый период");
        viewEmotionStatisticsButton.setCallbackData("viewEmotionStatistics");

        InlineKeyboardButton showRecordsButton = new InlineKeyboardButton();
        showRecordsButton.setText("Посмотреть записи эмоций");
        showRecordsButton.setCallbackData("showRecords");

        line1.add(tellNewEmotionsButton);
        line2.add(viewEmotionStatisticsButton);
        line3.add(showRecordsButton);

        keyboard.add(line1);
        keyboard.add(line2);
        keyboard.add(line3);

        result.setKeyboard(keyboard);

        return result;
    }

    private SendMessage createChoiceDescriptionMessage (Update update, String emotion){
        Long chatId = update.getCallbackQuery().getMessage().getChat().getId();
        final String text = "Хочешь рассказать мне, как ты испытал " + emotion.toLowerCase() + "? ^-^";
        InlineKeyboardMarkup keyboard = createChoiceDescriptionKeyboard(emotion);

        SendMessage result = new SendMessage();

        result.setChatId(chatId.toString());
        result.setText(text);
        result.setReplyMarkup(keyboard);

        return result;
    }

    private InlineKeyboardMarkup createChoiceDescriptionKeyboard (String emotion){
        InlineKeyboardMarkup result = new InlineKeyboardMarkup();

        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();

        List<InlineKeyboardButton> line1 = new ArrayList<>();

        InlineKeyboardButton yesButton = new InlineKeyboardButton();
        InlineKeyboardButton noButton = new InlineKeyboardButton();

        yesButton.setText("Да :3");
        yesButton.setCallbackData("yes" + emotion);

        noButton.setText("Нет ;(");
        noButton.setCallbackData("no" + emotion);

        line1.add(yesButton);
        line1.add(noButton);

        keyboard.add(line1);

        result.setKeyboard(keyboard);

        return result;
    }

    private SendMessage createEnterDescriptionMessage (Update update){
        Long chatId = update.getCallbackQuery().getMessage().getChat().getId();
        String text = "Хорошо, тогда введи то, что произошло, я очень хочу выслушать тебя <3<3<3";

        SendMessage result = new SendMessage();
        result.setChatId(chatId.toString());
        result.setText(text);
        //TODO: РЕШИ ПРОБЛЕМУ С ВОСПРИЯТИЕМ
        return result;
    }

    private SendMessage createFinalMessage (Update update, boolean isHavingDescription){
        Long chatId = update.hasMessage() ? update.getMessage().getChatId() : update.getCallbackQuery().getMessage().getChat().getId();
        String text;
        if (isHavingDescription) {
            text = "Всегда хорошо поделиться с кем-то своими чувствами, спасибо, мне было очень интересно послушать тебя :)" +
                    "\nЭмоция успешно внесена\n(Для продолжения в меню (слева-снизу) тыкни 'Продолжить...')";
        } else {
            text = "Ну хорошо, я всё понимаю <3." +
                    "\nЭмоция успешно внесена\n(Для продолжения в меню (слева-снизу) тыкни 'Продолжить...')";
        }

        SendMessage result = new SendMessage();
        result.setText(text);
        result.setChatId(chatId.toString());

        return result;
    }

    public String getCurrentDate (){
        String result = calendar.get(Calendar.YEAR) + "-" + (calendar.get(Calendar.MONTH) + 1) + "-" +
                calendar.get(Calendar.DAY_OF_MONTH);
        return result;
    }

    private SendMessage createChoiceStatisticMessage(Update update) {
        Long chatId = update.getCallbackQuery().getMessage().getChat().getId();
        String text = "За какой период ты хочешь получить статистику? ;)";
        InlineKeyboardMarkup keyBoard = createChoiceStatisticKeyBoard();

        SendMessage result = new SendMessage();
        result.setChatId(chatId.toString());
        result.setText(text);
        result.setReplyMarkup(keyBoard);

        return result;
    }

    private InlineKeyboardMarkup createChoiceStatisticKeyBoard(){
        InlineKeyboardMarkup result = new InlineKeyboardMarkup();

        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();
        String[] statisticArray = { "1 день", "3 Дня", "1 Неделя", "2 Недели", "1 Месяц", "6 месяцев", "1 Год",
                "За всё время",};

        for (int i = 0; i < statisticArray.length; i++){
            List<InlineKeyboardButton> currentLine = new ArrayList<>();

            InlineKeyboardButton button = new InlineKeyboardButton();
            button.setText(statisticArray[i]);
            button.setCallbackData(statisticArray[i] + "STAT");

            currentLine.add(button);

            keyboard.add(currentLine);
        }

        result.setKeyboard(keyboard);

        return result;
    }


}
//Класс, как и всю программу (Телеграмм бот "Дневник эмоций") создал Чепиго Михаил
