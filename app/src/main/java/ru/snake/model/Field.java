package ru.snake.model;

import ru.snake.model.entities.BaseEntity;
import ru.snake.model.entities.Food;
import ru.snake.model.entities.SnakeHead;
import ru.snake.model.entities.SnakeSegment;

import java.util.ArrayList;
import java.util.List;

import static ru.snake.controller.parsers.SnakeParser.wrap;

public class Field {
    private final int width;
    private final int height;

    private final List<List<List<BaseEntity>>> field;

    public Field(int width, int height) {
        this.width = width;
        this.height = height;

        field = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            field.add(new ArrayList<>());
            for (int y = 0; y < height; y++) {
                field.get(x).add(new ArrayList<>());
            }
        }
    }

    public List<List<List<BaseEntity>>> getField() {
        return field;
    }

    public int getWidth() {
        return width;
    }
    public int getHeight() {
        return height;
    }

    public int[] findFreeSquare(int size) {

        int startX = (int) (Math.random() * width);
        int startY = (int) (Math.random() * height);

        for (int i = 0; i < width; i++) {
            for (int j = 0; j < height; j++) {

                int x = (startX + i) % width;
                int y = (startY + j) % height;

                boolean free = true;

                for (int dx = 0; dx < size && free; dx++) {
                    for (int dy = 0; dy < size; dy++) {

                        int realX = (x + dx) % width;
                        int realY = (y + dy) % height;

                        if (!field.get(realX).get(realY).isEmpty()) {
                            free = false;
                            break;
                        }
                    }
                }

                if (free)
                    return new int[]{x, y};
            }
        }
        return null;
    }

    public void printField() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                List<BaseEntity> cell = field.get(x).get(y);
                if (cell.isEmpty()) {
                    System.out.print("null ");
                } else {
                    System.out.print(cell.toString() + " ");
                }
            }
            System.out.println();
        }
    }

    private void clearField() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                field.get(x).get(y).clear();
            }
        }
    }

    public void updateField(List<SnakeHead> heads, List<Food> foods) {
        clearField();

        for (SnakeHead head : heads) {
            if (head==null) {
                continue;
            }
            field.get(head.getX()).get(head.getY()).add(head);
            SnakeSegment segment = head.getNextTail();
            while (segment != null) {
                field.get(segment.getX()).get(segment.getY()).add(segment);
                segment = segment.getNextTail();
            }
        }

        for (Food food : foods) {
            field.get(food.getX()).get(food.getY()).add(food);
        }
    }

    public Food createFood() {
        int[] pos = findFreeSquare(1);
        if (pos == null)
            return null;

        int x = pos[0];
        int y = pos[1];

        Food food = new Food(x, y);

        field.get(x).get(y).add(food);

        return food;
    }

    public Food createFood(int x, int y) {
        Food food = new Food(x, y);

        field.get(x).get(y).add(food);

        return food;
    }

    public void eatFood(int width, int height, List<Player> players, List<Food> foodList) {
        for (Player player : players) {
            SnakeHead head = player.getSnakeHead();
            if (head == null) {
                continue;
            }
            int nextX = head.getX();
            int nextY = head.getY();
            switch (head.getDirection()) {
                case UP -> nextY = wrap(nextY + 1, height);
                case DOWN -> nextY = wrap(nextY - 1, height);
                case LEFT -> nextX = wrap(nextX - 1, width);
                case RIGHT -> nextX = wrap(nextX + 1, width);
            }

            List<BaseEntity> cell = field.get(nextX).get(nextY);

            for (BaseEntity entity : new ArrayList<>(cell)) {
                System.out.println(cell);
                if (entity instanceof Food) {
                    System.out.println("FOOD EATEN");
                    System.out.println("FOOD LIST BEFORE " + foodList.size());
                    head.grow();
                    cell.remove(entity);
                    foodList.remove(entity);
                    System.out.println("FOOD LIST AFTER " + foodList.size());
                    player.addScore();
                }
            }
        }

    }

    public List<Food> destroySnakes(List<Player> players) {
        List<Food> foodList = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                List<BaseEntity> cell = field.get(x).get(y);

                List<SnakeHead> heads = new ArrayList<>();
                boolean hasSegment = false;

                for (BaseEntity e : cell) {
                    if (e instanceof SnakeHead h) {
                        heads.add(h);
                    } else if (e instanceof SnakeSegment) {
                        hasSegment = true;
                    }
                }

                if (heads.size() > 1 || (hasSegment && !heads.isEmpty())) {
                    for (SnakeHead h : heads) {
                        cell.remove(h);
                        players.removeIf(p -> p.getSnakeHead() != null && p.getSnakeHead().getPlayerId() == h.getPlayerId());
                        // Удаляем все сегменты змейки из поля и с шансом 50% создаем еду
                        removeSnakeAndCreateFood(h, foodList);
                    }
                }
            }
        }
        return foodList;
    }

    /**
     * Удаляет змейку из поля и с 50% шансом создает еду на месте каждого сегмента
     */
    private void removeSnakeAndCreateFood(SnakeHead head, List<Food> foodList) {
        SnakeSegment current = head;
        while (current != null) {
            // Удаляем текущий сегмент из клетки (если еще не удален)
            List<BaseEntity> cell = field.get(current.getX()).get(current.getY());
            cell.remove(current);
            
            // С 50% шансом создаем еду на этом месте
            if (Math.random() < 0.5) {
                foodList.add(createFood(current.getX(), current.getY()));
            }
            
            // Переходим к следующему сегменту
            current = current.getNextTail();
        }
    }

    public void setFood(Food food) {
        field.get(food.getX()).get(food.getY()).add(food);
    }
}