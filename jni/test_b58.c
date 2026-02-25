#include <stdio.h>
#include <string.h>
#include <stdint.h>

static const char *B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

int main() {
    const char *addr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
    int len = strlen(addr), zc = 0;
    
    while (zc < len && addr[zc] == '1') zc++;
    
    uint8_t buf[256] = {0};
    int j;
    
    for (int i = 0; i < len; i++) {
        const char *p = strchr(B58, addr[i]);
        if (!p) { printf("Invalid char: %c\n", addr[i]); return 1; }
        int c = (int)(p - B58);
        int carry = c;
        for (int k = 255; k >= 0; k--) {
            carry += 58 * buf[k];
            buf[k] = carry & 0xff;
            carry >>= 8;
        }
    }
    
    j = 0;
    while (j < 256 && buf[j] == 0) j++;
    
    printf("Address: %s\n", addr);
    printf("Leading zeros: %d\n", zc);
    printf("Decoded (%d bytes): ", zc + (256 - j));
    for (int i = 0; i < zc; i++) printf("00 ");
    for (int i = j; i < 256; i++) printf("%02x", buf[i]);
    printf("\n");
    
    // Expected: 00ae23ea8cb84a170d27e325b08363af3b8674530e00e876481700
    printf("\nExpected: 00ae23ea8cb84a170d27e325b08363af3b8674530e00e876481700\n");
    
    return 0;
}
