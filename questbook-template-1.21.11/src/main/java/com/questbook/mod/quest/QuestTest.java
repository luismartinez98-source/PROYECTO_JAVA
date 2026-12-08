
package com.questbook.mod.quest;

public class QuestTest {

    public static void main(String[] args) {

        QuestProgress progress = new QuestProgress("monster_hunter");

        System.out.println("Initial state:");
        System.out.println("Active: " + progress.isActive());
        System.out.println("Completed: " + progress.isCompleted());

        progress.activate();

        System.out.println("\nAfter activation:");
        System.out.println("Active: " + progress.isActive());

        progress.complete();

        System.out.println("\nAfter completion:");
        System.out.println("Active: " + progress.isActive());
        System.out.println("Completed: " + progress.isCompleted());
    }
}
