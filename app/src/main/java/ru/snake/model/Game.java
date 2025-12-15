package ru.snake.model;

import ru.snake.model.entities.Food;
import ru.snake.model.entities.SnakeHead;

import java.util.ArrayList;
import java.util.List;

public class Game {
    Field field;
    int width;
    int height;


    List<Food> foodList = new ArrayList<>();

    String gameName;
    public void createGame(int width, int height, String gameName) {
        this.field = new Field(width, height);
        this.width = width;
        this.height = height;
        this.gameName = gameName;
    }


    public int[] spawnPlayer(long id) {
        synchronized (field) {

            int[] pos = field.findFreeSquare(5);
            if (pos == null) {
                System.out.println("Нет свободного места для игрока " + id);
                return null;
            }

            int startX = pos[0];
            int startY = pos[1];

            System.out.println("Игрок " + id + " спавнится в: " + startX + ", " + startY);


            return new int[]{startX, startY};
        }
    }



    public int getWidth() {
        return width;
    }
    public int getHeight() {
        return height;
    }

    public Field getField() {
        return field;
    }


    public void updateField(List<Player> players, List<Food> foods) {
        List<SnakeHead> snakeHeads = new ArrayList<>();

        for (Player player : players) {
            snakeHeads.add(player.getSnakeHead());
        }
        field.updateField(snakeHeads, foods);
    }

    public void updateFood(int number) {
        for (int i = foodList.size(); i < number; i++) {
            Food food = field.createFood();
            if (food==null) {
                break;
            }
            foodList.add(food);
        }
    }

    public List<Food> getFoodList() {
        return foodList;
    }

    public void eatFood(List<Player> players) {
        field.eatFood(width, height, players, foodList);
    }

    public void destroySnakes(List<Player> players) {
        foodList.addAll(field.destroySnakes(players));
    }

    public String getGameName() {
        return gameName;
    }

    public void setFoodList(List<Food> foodList) {
        this.foodList = foodList;
        for (Food food : foodList) {
            field.setFood(food);
        }
    }
}
