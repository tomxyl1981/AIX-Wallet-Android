#include <stdio.h>
#include <string.h>
#include <stdint.h>

static const char *B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
static const int B58_MAP[128] = {
    -1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,
    -1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,
    -1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,-1,
    0,1,2,3,4,5,6,7,8,-1,-1,-1,-1,-1,-1,
    -1,9,10,11,12,13,14,15,16,-1,17,18,19,20,21,-1,
    22,23,24,25,26,27,28,29,30,31,32,-1,-1,-1,-1,-1,
    -1,33,34,35,36,37,38,39,40,41,42,43,-1,44,45,46,
    47,48,49,50,51,52,53,54,55,56,57,-1,-1,-1,-1,-1
};

int base58_decode(const char *in, uint8_t *out) {
    int len = strlen(in);
    uint8_t buf[256] = {0};
    
    for (int i = 0; i < len; i++) {
        int c = B58_MAP[(int)in[i]];
        if (c < 0) return -1;
        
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
    
    // Build result
    int out_len = ones + (256 - start);
    memset(out, 0, ones);
    memcpy(out + ones, buf + start, 256 - start);
    
    return out_len;
}

int main() {
    const char *addr = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";
    uint8_t out[64];
    
    int len = base58_decode(addr, out);
    printf("Address: %s\n", addr);
    printf("Decoded (%d bytes): ", len);
    for (int i = 0; i < len; i++) printf("%02x", out[i]);
    printf("\n");
    printf("Expected: 00ae23ea8cb84a170d27e325b08363af3b8674530e00e876481700\n");
    
    return 0;
}
