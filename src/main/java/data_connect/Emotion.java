package data_connect;

import java.util.Date;

public class Emotion {
    private Long emotionId;
    private Long ownerId;
    private String date;
    private String valueEmotion;
    private String description;
    private Boolean isWaitingDescription;

    public Emotion(Long ownerId, String date, String valueEmotion, boolean isWaitingDescription){
        this.ownerId = ownerId;
        this.date = date;
        this.valueEmotion = valueEmotion;
        this.isWaitingDescription = isWaitingDescription;
    }

    public Emotion(Long emotionId, Long ownerId, String date, String valueEmotion){
        this.emotionId = emotionId;
        this.ownerId = ownerId;
        this.date = date;
        this.valueEmotion = valueEmotion;
    }

    public Emotion(Long ownerId, String date, String valueEmotion, String description){
        this.emotionId = emotionId;
        this.ownerId = ownerId;
        this.date = date;
        this.valueEmotion = valueEmotion;
        this.description = description;
    }

    public String getDate() {
        return date;
    }

    public Long getEmotionId() {
        return emotionId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getValueEmotion() {
        return valueEmotion;
    }

    public boolean hasDescription(){
        return !description.equals("null");
    }

    public String getDescription() {
        return description;
    }

    public int getWaitingDescription(){
        return isWaitingDescription ? 1 : 0;
    }

    public void setDescription(String description) {
        this.description = description;
        setWaitingDescription(false);
    }

    public void setWaitingDescription(boolean waitingDescription) {
        isWaitingDescription = waitingDescription;
    }
}
//Класс, как и всю программу (Телеграмм бот "Дневник эмоций") создал Чепиго Михаил