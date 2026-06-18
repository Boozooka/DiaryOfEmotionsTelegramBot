package data_connect;

public class User {
    private Long userId;
    private String userName;

    public User(Long userId, String userName){
        this.userId = userId;
        this.userName = userName;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }
}
//Класс, как и всю программу (Телеграмм бот "Дневник эмоций") создал Чепиго Михаил