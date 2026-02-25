#include <stdio.h>
#include <string.h>
#include <stdint.h>

static const char *B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

int base58_decode(const char *in, uint8_t *out) {
    int len = strlen(in);
    uint8_t buf[256] = {0};
    
    for (int i = 0; i < len; i++) {
        const char *p = strchr(B58, in[i]);
        if (!p) {
            printf("Invalid char: '%c' (0x%02x)\n", in[i], in[i]);
            return -1;
        }
        int c = (int)(p - B58);
        printf("Char '%c' -> %d\n", in[i], c);
        
        uint32_t carry = c;
        for (int k = 255; k >= 0; k--) {
            carry += 58 * buf[k];
            buf[k] = carry & 0xFF;
            carry >>= 8;
        }
    }
    
    // Find start
    int start = 0;
    while (start < 256 && buf[start] == 0) start++;
    
    // Count leading '1's in input
    int ones = 0;
    while (ones < len && in[ones] == '1') ones++;
    
    printf("Leading ones: %d, data start: %d, data len: %d\n", ones, start, 256-start);
    
    // Build result
    int out_len = ones + (256 - start);
    memset(out, 0, ones);
    memcpy(out + ones, buf + start, 256 - start);
    
    printf("Buffer from %d: ", start);
    for (int i = start; i < 256 && i < start+30; i++) printf("%02x", buf[i]);
    printf("\n");
    
    return out_len;
}

int main() {
    const char *addr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
    uint8_t out[64];
    
    printf("B58 alphabet: %s\n\n", B58);
    
    int len = base58_decode(addr, out);
    printf("\nDecoded (%d bytes): ", len);
    for (int i = 0; i < len; i++) printf("%02x", out[i]);
    printf("\n");
    printf("Expected: 00ae23ea8cb84a170d27e325b08363af3b8674530e00e876481700\n");
    
    return 0;
}
