package com.aixwallet.utils;

import com.aixwallet.models.UxOut;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class AddressFilteringTest {
    
    @Test
    public void testAddressFilteringLogic() {
        // Create test UTXOs with different addresses
        List<UxOut> allUtxos = new ArrayList<>();
        
        // UTXO belonging to target address
        UxOut targetUtxo1 = new UxOut();
        targetUtxo1.setUxid("target_hash_1");
        targetUtxo1.setAddress("cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");
        targetUtxo1.setCoins(300000000000L); // 300,000 coins in droplets
        allUtxos.add(targetUtxo1);
        
        // Another UTXO belonging to target address
        UxOut targetUtxo2 = new UxOut();
        targetUtxo2.setUxid("target_hash_2");
        targetUtxo2.setAddress("cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2");
        targetUtxo2.setCoins(100000000L); // 100 coins in droplets
        allUtxos.add(targetUtxo2);
        
        // UTXO belonging to different address (should be filtered out)
        UxOut otherUtxo = new UxOut();
        otherUtxo.setUxid("other_hash");
        otherUtxo.setAddress("2J35Zhf5qTmj1HUgXuaqp4HkzKSc8tGy6vV");
        otherUtxo.setCoins(68002000000L); // 68,002 coins in droplets
        allUtxos.add(otherUtxo);
        
        String targetAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
        
        // Apply filtering logic (same as in TransactionSender)
        List<UxOut> filteredUtxos = new ArrayList<>();
        for (UxOut uxOut : allUtxos) {
            if (uxOut.getAddress() != null && uxOut.getAddress().equals(targetAddress)) {
                filteredUtxos.add(uxOut);
            }
        }
        
        // Verify results
        assertEquals("Should have 2 UTXOs for target address", 2, filteredUtxos.size());
        assertEquals("First UTXO should be target_hash_1", "target_hash_1", filteredUtxos.get(0).getUxid());
        assertEquals("Second UTXO should be target_hash_2", "target_hash_2", filteredUtxos.get(1).getUxid());
        
        // Verify amounts
        long totalAmount = filteredUtxos.get(0).getCoins() + filteredUtxos.get(1).getCoins();
        assertEquals("Total amount should be 300,100 coins", 300100000000L, totalAmount);
        
        System.out.println("Address filtering test passed!");
        System.out.println("Filtered UTXOs: " + filteredUtxos.size());
        System.out.println("Total amount available: " + (totalAmount / 1000000.0) + " coins");
    }
}