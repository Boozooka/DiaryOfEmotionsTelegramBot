package data_connect;

import com.mysql.cj.jdbc.Driver;

import java.sql.*;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

public class Connector {
    Calendar calendar;
    Connection connection;
    Statement mainBase;
    Statement twinkBase;
    public Connector(String url, String dataName, String password){
        try {
            DriverManager.registerDriver(new Driver());

            connection = DriverManager.getConnection(url, dataName, password);

            mainBase = connection.createStatement(ResultSet.TYPE_SCROLL_SENSITIVE,
                    ResultSet.CONCUR_UPDATABLE);
            twinkBase = connection.createStatement(ResultSet.TYPE_SCROLL_SENSITIVE,
                    ResultSet.CONCUR_UPDATABLE);

            calendar = new GregorianCalendar();
        } catch (SQLException ex){
            ex.printStackTrace();
        }
    }

    public void registerUser (User user){

        String username = user.getUserName();
        Long userId = user.getUserId();

        try {
            mainBase.executeUpdate("INSERT INTO users (user_id, username) values (" + userId
                    + ", '" + username + "')");
        } catch (SQLException ex){
            ex.printStackTrace();
        }
    }

    public boolean isExistForUserId (Long userId){
        try {
            ResultSet set = twinkBase.executeQuery("SELECT * FROM users WHERE user_id = " + userId);

            if (!set.isBeforeFirst()){
                return false;
            } else {
                return true;
            }
        } catch (SQLException ex){
            ex.printStackTrace();
        }
        return false;
    }

    public boolean isExistForUser (User user){
        return isExistForUserId(user.getUserId());
    }

    public List<Emotion> getUserEmotionsFromDate (User user, String date){
        try {
            ResultSet set = mainBase.executeQuery("SELECT * FROM emotions WHERE owner_id = " + user.getUserId());
            List<Emotion> result = new ArrayList<>();

            switch (date) {
                case "1 день" :
                    calendar.add(Calendar.DAY_OF_MONTH, -1);
                    break;
                case "3 Дня" :
                    calendar.add(Calendar.DAY_OF_MONTH, -3);
                    break;
                case "1 Неделя" :
                    calendar.add(Calendar.WEEK_OF_YEAR, -1);
                    break;
                case "2 Недели" :
                    calendar.add(Calendar.WEEK_OF_YEAR, -2);
                    break;
                case "1 Месяц" :
                    calendar.add(Calendar.MONTH, -1);
                    break;
                case "6 месяцев" :
                    calendar.add(Calendar.MONTH, -6);
                    break;
                case "1 Год" :
                    calendar.add(Calendar.YEAR, -1);
                    break;
                case "За всё время" :
                    calendar.add(Calendar.YEAR, -150);
                    break;
            }
            String dateStart = getCalendarDate();

            while (!set.isLast()){
                set.next();

                String dateCurrent = set.getObject("date", String.class);

                if (compareStringDate(dateStart, dateCurrent) != 1){
                    Long emotionId = set.getLong("emotion_id");
                    Long ownerId = set.getLong("owner_id");
                    String dateOfEmotion = set.getObject("date", String.class);
                    String valueEmotion = set.getString("value");
                    String description = set.getString("description");

                    Emotion emotion = new Emotion(emotionId, ownerId, dateOfEmotion, valueEmotion);
                    emotion.setDescription(description);

                    result.add(emotion);
                }
            }
            calendar = new GregorianCalendar();
            return result;

        } catch (SQLException ex){
            ex.printStackTrace();
        }
        return null;
    }

    public Emotion getEmotionForId (Long emotionId){
        try {
            ResultSet set = twinkBase.executeQuery("SELECT * FROM emotions WHERE emotion_id = " + emotionId);
            set.next();

            Long ownerId = set.getLong("owner_id");
            String date = set.getObject("date", String.class);
            String valueEmotion = set.getString("value");
            String description = set.getString("description");

            Emotion emotion = new Emotion(emotionId, ownerId, date, valueEmotion);
            emotion.setDescription(description);

            return emotion;
        } catch (SQLException ex){
            ex.printStackTrace();
        }
        return null;
    }

    public void addEmotion (User user, Emotion emotion){
        try {
            mainBase.executeUpdate("INSERT INTO emotions (value, owner_id, date, is_waiting_description, description)" +
                    " values ('" + emotion.getValueEmotion() + "', " + emotion.getOwnerId() + ", '" + emotion.getDate() + "', " +
                    emotion.getWaitingDescription() + ", '" + emotion.getDescription() + "')");


        } catch (SQLException ex){
            ex.printStackTrace();
        }
    }

    public User findUserById (Long userId){
        try {
            if (isExistForUserId(userId)){
                ResultSet set = twinkBase.executeQuery("SELECT * FROM users WHERE user_id = " + userId);
                set.next();
                User result = new User(set.getLong("user_id"),
                        set.getString("username"));

                return result;
            } else {
                return null;
            }
        } catch (SQLException ex){
            ex.printStackTrace();
        }
        return null;
    }

    public boolean lastEmotionIsWaitingDescription (User user){
        try {
            ResultSet set = mainBase.executeQuery("SELECT * FROM emotions WHERE owner_id = " + user.getUserId());

            set.last();

            if (set.getBoolean("is_waiting_description")){
                return true;
            } else {
                return false;
            }
        } catch (SQLException ex){
            ex.printStackTrace();
        }
        return false;
    }

    public void setDescriptionOnLastUsersEmotion (User user, String description){
        try {
            ResultSet set = twinkBase.executeQuery("SELECT * FROM emotions WHERE owner_id = " + user.getUserId());

            set.last();
            Long waiterEmotionId = set.getLong("emotion_id");

            mainBase.executeUpdate("UPDATE emotions SET description = '" + description + "', " +
                    "is_waiting_description = 0 WHERE emotion_id = " + waiterEmotionId);
        } catch (SQLException ex){
            ex.printStackTrace();
        }
    }

    public String getCalendarDate (){
        String result = calendar.get(Calendar.YEAR) + "-" + (calendar.get(Calendar.MONTH) + 1) + "-" +
                calendar.get(Calendar.DAY_OF_MONTH);
        return result;
    }

    public int compareStringDate (String startDate, String currentDate){
        String[] startDateArr = startDate.split("-");
        String[] currentDateArr = currentDate.split("-");

        int countOfMinuteStartDate = Integer.parseInt(startDateArr[0]) * 12 * 30 +
                Integer.parseInt(startDateArr[1]) * 30 + Integer.parseInt(startDateArr[2]);
        int countOfMinuteCurrDate = Integer.parseInt(currentDateArr[0]) * 12 * 30 +
                Integer.parseInt(currentDateArr[1]) * 30 + Integer.parseInt(currentDateArr[2]);

        return Integer.compare(countOfMinuteStartDate, countOfMinuteCurrDate);
    }
}
//Класс, как и всю программу (Телеграмм бот "Дневник эмоций") создал Чепиго Михаил