"""豆包流式语音识别 (v3 大模型 API)"""
import sys, io, json, uuid, struct, gzip, time, wave, threading
import websocket

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

# ---- 控制台凭据 ----
APPID = "1496832020"
ACCESS_TOKEN = "YZ58Yh6B50-3ndD_vn0g_zmFArbXz06t"
RESOURCE_ID = "volc.bigasr.sauc.duration"
WS_URL = "wss://openspeech.bytedance.com/api/v3/sauc/bigmodel"


# ---- 二进制协议 ----
# 客户端发送: [header 4B][payload_size 4B][payload]
# 服务端返回: [header 4B][sequence 4B][payload_size 4B][payload]

def _client_pack(msg_type, flags, ser, comp, payload):
    hdr = bytes([0x11, (msg_type << 4) | flags, (ser << 4) | comp, 0x00])
    return hdr + struct.pack(">I", len(payload)) + payload


def full_client_request(params):
    return _client_pack(1, 0, 1, 1, gzip.compress(json.dumps(params).encode()))


def audio_only_request(pcm_data, last=False):
    return _client_pack(2, 2 if last else 0, 0, 1, gzip.compress(pcm_data))


def parse_response(data):
    """返回 (json_dict, is_final)"""
    if len(data) < 12:
        return None, False
    flags = data[1] & 0x0F
    comp = data[2] & 0x0F
    size = struct.unpack(">I", data[8:12])[0]
    payload = data[12:12 + size]
    if comp == 1:
        payload = gzip.decompress(payload)
    try:
        return json.loads(payload), (flags & 0x02) != 0
    except:
        return None, False


# ---- 识别 WAV 文件 ----

def transcribe_file(audio_path):
    with wave.open(audio_path, 'rb') as wf:
        assert wf.getsampwidth() == 2 and wf.getnchannels() == 1, "需要 16bit 单声道 WAV"
        rate = wf.getframerate()
        pcm = wf.readframes(wf.getnframes())
    print(f"音频: {len(pcm) / rate / 2:.1f}s, {rate}Hz")

    ws = websocket.create_connection(WS_URL, header=[
        f"X-Api-App-Key: {APPID}",
        f"X-Api-Access-Key: {ACCESS_TOKEN}",
        f"X-Api-Resource-Id: {RESOURCE_ID}",
        f"X-Api-Connect-Id: {uuid.uuid4()}",
    ], timeout=10)

    ws.send(full_client_request({
        "audio": {"format": "pcm", "rate": rate},
        "request": {"model_name": "bigmodel", "enable_itn": True, "enable_punc": True, "result_type": "single"},
    }), opcode=0x2)

    final_text = []
    done = threading.Event()

    def recv_loop():
        while not done.is_set():
            try:
                frame = ws.recv_frame()
                if frame.opcode == 0x8:
                    break
                if frame.opcode != 0x2:
                    continue
                r, is_final = parse_response(frame.data)
                if not r:
                    continue
                text = r.get("result", {}).get("text", "")
                if text:
                    if is_final:
                        final_text.append(text)
                        print(f"\n[final] {text}")
                    else:
                        print(f"\r[...] {text}", end="", flush=True)
            except websocket.WebSocketTimeoutException:
                continue
            except:
                break

    ws.settimeout(0.5)
    t = threading.Thread(target=recv_loop, daemon=True)
    t.start()

    chunk_ms = 200
    chunk_size = rate * 2 * chunk_ms // 1000
    for i in range(0, len(pcm), chunk_size):
        chunk = pcm[i:i + chunk_size]
        last = (i + chunk_size >= len(pcm))
        ws.send(audio_only_request(chunk, last), opcode=0x2)
        time.sleep(chunk_ms / 1000)

    time.sleep(3)
    done.set()
    t.join(timeout=2)
    ws.close()
    return "".join(final_text)


# ---- 麦克风实时识别 (需要 pyaudio) ----

def transcribe_mic(duration=30):
    import pyaudio

    RATE = 16000
    CHUNK = RATE * 2 // 5  # 200ms

    ws = websocket.create_connection(WS_URL, header=[
        f"X-Api-App-Key: {APPID}",
        f"X-Api-Access-Key: {ACCESS_TOKEN}",
        f"X-Api-Resource-Id: {RESOURCE_ID}",
        f"X-Api-Connect-Id: {uuid.uuid4()}",
    ], timeout=10)

    ws.send(full_client_request({
        "audio": {"format": "pcm", "rate": RATE},
        "request": {"model_name": "bigmodel", "enable_itn": True, "enable_punc": True, "result_type": "single"},
    }), opcode=0x2)

    done = threading.Event()

    def recv_loop():
        while not done.is_set():
            try:
                frame = ws.recv_frame()
                if frame.opcode != 0x2:
                    continue
                r, is_final = parse_response(frame.data)
                if not r:
                    continue
                text = r.get("result", {}).get("text", "")
                if text:
                    if is_final:
                        print(f"\n{text}")
                    else:
                        print(f"\r  {text}", end="", flush=True)
            except:
                if not done.is_set():
                    continue
                break

    ws.settimeout(0.5)
    threading.Thread(target=recv_loop, daemon=True).start()

    pa = pyaudio.PyAudio()
    stream = pa.open(format=pyaudio.paInt16, channels=1, rate=RATE, input=True, frames_per_buffer=CHUNK // 2)
    print(f"录音中... (最长 {duration}s, Ctrl+C 停止)\n")

    try:
        for _ in range(duration * 1000 // 200):
            data = stream.read(CHUNK // 2, exception_on_overflow=False)
            last = False
            ws.send(audio_only_request(data, last), opcode=0x2)
    except KeyboardInterrupt:
        print("\n\n停止录音")

    ws.send(audio_only_request(b'\x00' * 320, last=True), opcode=0x2)
    time.sleep(2)
    done.set()
    stream.stop_stream()
    stream.close()
    pa.terminate()
    ws.close()


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("用法:")
        print("  python asr_streaming.py <wav文件>   识别 WAV 文件")
        print("  python asr_streaming.py --mic       麦克风实时识别 (需要 pyaudio)")
    elif sys.argv[1] == "--mic":
        transcribe_mic()
    else:
        result = transcribe_file(sys.argv[1])
        print(f"\n== 完整结果: {result}")
