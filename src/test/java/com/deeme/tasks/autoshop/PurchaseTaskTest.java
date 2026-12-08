package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.config.types.Condition;

class PurchaseTaskTest {

    private static PurchaseTask task(int maxAmount, int amount) {
        ShopItemData data = new ShopItemData();
        data.maxAmount = maxAmount;
        return new PurchaseTask(new StubBuyItemConfig(), data, amount);
    }

    @Test
    void splitsTheOrderInBatchesAllowedByTheShop() {
        PurchaseTask task = task(5, 12);

        assertEquals(12, task.getRemaining());
        assertEquals(5, task.takeBatch());
        assertEquals(7, task.getRemaining());
        assertEquals(5, task.takeBatch());
        assertEquals(2, task.getRemaining());
        assertEquals(2, task.takeBatch());
        assertEquals(0, task.getRemaining());
    }

    @Test
    void takesEverythingAtOnceWhenTheShopHasNoLimit() {
        PurchaseTask task = task(0, 7);

        assertEquals(7, task.takeBatch());
        assertEquals(0, task.getRemaining());
    }

    private static final class StubBuyItemConfig implements BuyItemConfig {
        @Override
        public long getNextCheck() {
            return 0;
        }

        @Override
        public void setNextCheck(long nextCheck) {
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public int getTimeToCheck() {
            return 5;
        }

        @Override
        public int getQuantity() {
            return 0;
        }

        @Override
        public ShopItem getShopItem() {
            return null;
        }

        @Override
        public Condition getCondition() {
            return null;
        }

        @Override
        public QuantityCondition getQuantityCondition() {
            return null;
        }
    }
}
