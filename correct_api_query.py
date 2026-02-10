
import requests
import json

def query_balance(address):
    """使用正确的API端点查询地址余额"""
    api_url = f"http://www.aixexplorer.tech/api/balance?addrs={address}"

    try:
        headers = {
            'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36',
            'Accept': 'application/json, text/plain, */*',
            'Accept-Language': 'en-US,en;q=0.9'
        }

        print(f"正在查询地址: {address}")
        print(f"API URL: {api_url}")

        response = requests.get(api_url, headers=headers, timeout=10)

        if response.status_code == 200:
            try:
                data = response.json()
                print("成功获取JSON数据:")
                print(json.dumps(data, indent=2))

                # 尝试解析余额信息
                if isinstance(data, dict):
                    if 'balance' in data:
                        balance = data['balance']
                        print(f"\n余额: {balance} AIX")
                    elif 'balances' in data and isinstance(data['balances'], list) and len(data['balances']) > 0:
                        balance = data['balances'][0]
                        print(f"\n余额: {balance} AIX")
                    else:
                        print("\n未找到余额信息")
                elif isinstance(data, list) and len(data) > 0:
                    balance = data[0]
                    print(f"\n余额: {balance} AIX")
                else:
                    print("\n无法解析返回的数据结构")

            except json.JSONDecodeError:
                print("返回的不是有效的JSON数据")
                print(f"响应内容: {response.text[:200]}...")
        else:
            print(f"请求失败，状态码: {response.status_code}")
            print(f"响应内容: {response.text[:200]}...")

    except Exception as e:
        print(f"请求出错: {str(e)}")

def main():
    # 要查询的地址
    address = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2"
    query_balance(address)

if __name__ == "__main__":
    main()
