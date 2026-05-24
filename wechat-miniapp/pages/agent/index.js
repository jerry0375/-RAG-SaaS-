const BASE_URL = 'http://localhost:8080';
const TOKEN_KEY = 'sky_user_token';

function createMessage(role, content, loading) {
  return {
    id: 'msg-' + Date.now() + '-' + Math.floor(Math.random() * 100000),
    role: role,
    content: content || '',
    loading: !!loading
  };
}

Page({
  data: {
    inputValue: '',
    isGenerating: false,
    scrollTo: 'scroll-bottom',
    streamStatus: '',
    quickPrompts: [
      '今天有什么招牌菜？',
      '帮我配一份午餐',
      '有什么适合两个人吃？'
    ],
    messages: [
      createMessage('ai', '你好，我是苍穹点餐助理。你可以问我今天有哪些菜值得点，或者告诉我口味、人数和预算。')
    ]
  },

  onLoad() {
    this.loadHistory();
  },

  loadHistory() {
    const token = this.getToken();
    if (!token) return;

    this.setData({
      streamStatus: '正在拉取历史记录...'
    });

    wx.request({
      url: BASE_URL + '/user/chat/history',
      method: 'GET',
      header: {
        'content-type': 'application/json',
        'authentication': token
      },
      success: (res) => {
        let historyData = [];
        if (res.data && res.data.code === 1 && res.data.data) {
          historyData = res.data.data;
        }

        if (historyData.length > 0) {
          const historyMessages = historyData.map(item => {
            let roleStr = item.role === 'user' ? 'user' : 'ai';
            return createMessage(roleStr, item.content, false);
          });
          
          this.setData({
            messages: [...historyMessages, createMessage('ai', '欢迎回来！上面的历史记录我已经记住了，我们可以继续聊！')],
            streamStatus: '',
            scrollTo: 'scroll-bottom'
          });
        } else {
           this.setData({ streamStatus: '' });
        }
      },
      fail: () => {
         this.setData({ streamStatus: '' });
      }
    });
  },

  onUnload() {
    this.abortStream();
    this.clearTypingTimer();
  },

  onInput(event) {
    this.setData({
      inputValue: event.detail.value
    });
  },

  sendQuickPrompt(event) {
    const text = event.currentTarget.dataset.text;
    this.sendMessage(text);
  },

  sendMessage(eventOrText) {
    if (this.data.isGenerating) {
      return;
    }

    const message = typeof eventOrText === 'string'
      ? eventOrText
      : (this.data.inputValue || '').trim();

    if (!message) {
      wx.showToast({
        title: '先输入问题',
        icon: 'none'
      });
      return;
    }

    const token = this.getToken();
    if (!token) {
      wx.showModal({
        title: '需要先登录',
        content: '请先回到点餐页完成微信授权登录，再来找我推荐菜品。',
        confirmText: '去点餐页',
        success: (res) => {
          if (res.confirm) {
            wx.reLaunch({
              url: '/pages/index/index'
            });
          }
        }
      });
      return;
    }

    const userMessage = createMessage('user', message);
    const aiMessage = createMessage('ai', '', true);
    const messages = this.data.messages.concat(userMessage, aiMessage);

    this._currentAiId = aiMessage.id;
    this._streamFinished = false;

    this.setData({
      messages: messages,
      inputValue: '',
      isGenerating: true,
      streamStatus: '正在读取菜单和生成建议',
      scrollTo: 'scroll-bottom'
    });

    this.startChat(message, token);
  },

  startChat(message, token) {
    const requestTask = wx.request({
      url: BASE_URL + '/user/chat/ask',
      method: 'POST',
      data: {
        message: message
      },
      header: {
        'content-type': 'application/json',
        'authentication': token
      },
      success: (res) => {
        if (res.statusCode === 401) {
          this.failStream('登录状态已过期，请回到点餐页重新授权登录。');
          return;
        }

        if (res.statusCode < 200 || res.statusCode >= 300) {
          this.failStream('AI 助手暂时不可用，请稍后再试。');
          return;
        }

        const data = res.data || {};
        if (data.code !== 1) {
          this.failStream(data.msg || 'AI 助手暂时不可用，请稍后再试。');
          return;
        }

        this.typeAnswer(data.data || '');
      },
      fail: () => {
        this.failStream('AI 助手暂时连接不上，请确认 Java 和 Python 服务都已启动。');
      },
      complete: () => {
        this._requestTask = null;
      }
    });

    this._requestTask = requestTask;
  },

  typeAnswer(answer) {
    const index = this.data.messages.findIndex((message) => message.id === this._currentAiId);
    const text = typeof answer === 'string' ? answer : String(answer || '');

    if (index === -1) {
      return;
    }

    if (!text) {
      this.failStream('我这次没有收到有效回复，请稍后再试一次。');
      return;
    }

    this.clearTypingTimer();

    const contentKey = 'messages[' + index + '].content';
    const loadingKey = 'messages[' + index + '].loading';
    let cursor = 0;
    let shown = '';

    this.setData({
      [contentKey]: '',
      [loadingKey]: false,
      streamStatus: '正在生成建议',
      scrollTo: 'scroll-bottom'
    });

    const tick = () => {
      if (cursor >= text.length) {
        this.setData({
          isGenerating: false,
          streamStatus: '',
          scrollTo: 'scroll-bottom'
        });
        this._typingTimer = null;
        return;
      }

      shown += text.slice(cursor, cursor + 2);
      cursor += 2;
      this.setData({
        [contentKey]: shown,
        streamStatus: '',
        scrollTo: 'scroll-bottom'
      });

      this._typingTimer = setTimeout(tick, 24);
    };

    tick();
  },

  startStream(message, token) {
    const requestTask = wx.request({
      url: BASE_URL + '/user/chat/stream',
      method: 'POST',
      data: {
        message: message
      },
      header: {
        'content-type': 'application/json',
        'authentication': token
      },
      responseType: 'arraybuffer',
      enableChunked: true,
      success: (res) => {
        if (res.statusCode === 401) {
          this.failStream('登录状态已过期，请回到点餐页重新授权登录。');
          return;
        }

        if (res.statusCode < 200 || res.statusCode >= 300) {
          this.failStream('AI 助手暂时不可用，请稍后再试。');
          return;
        }

        if (!this._hasChunk && res.data) {
          this.consumeText(this.decodeChunk(res.data));
        }
      },
      fail: (err) => {
        if (err && err.errMsg && err.errMsg.indexOf('abort') !== -1) {
          return;
        }
        this.failStream('AI 助手暂时连接不上，请确认 Java 和 Python 服务都已启动。');
      },
      complete: () => {
        if (!this._streamFinished) {
          this.finishStream();
        }
        this._requestTask = null;
      }
    });

    this._requestTask = requestTask;
    if (requestTask && requestTask.onChunkReceived) {
      requestTask.onChunkReceived((res) => {
        this._hasChunk = true;
        this.consumeText(this.decodeChunk(res.data));
      });
    }
  },

  consumeText(text) {
    if (!text) {
      return;
    }

    this._sseBuffer += text.replace(/\r\n/g, '\n');
    const parts = this._sseBuffer.split('\n\n');
    this._sseBuffer = parts.pop() || '';

    parts.forEach((part) => {
      this.consumeSseEvent(part);
    });
  },

  consumeSseEvent(rawEvent) {
    const lines = rawEvent.split('\n');
    const dataLines = lines
      .filter((line) => line.indexOf('data:') === 0)
      .map((line) => line.replace(/^data:\s?/, ''));

    if (dataLines.length === 0) {
      return;
    }

    const payload = dataLines.join('\n');
    if (payload === '[DONE]') {
      this.finishStream();
      return;
    }

    this.appendToCurrentAi(this.normalizePayload(payload));
  },

  normalizePayload(payload) {
    let text = payload;

    if (text.length >= 2 && text.charAt(0) === '"' && text.charAt(text.length - 1) === '"') {
      try {
        text = JSON.parse(text);
      } catch (e) {
        text = text.substring(1, text.length - 1);
      }
    }

    return text.replace(/\\n/g, '\n');
  },

  appendToCurrentAi(text) {
    const index = this.data.messages.findIndex((message) => message.id === this._currentAiId);
    if (index === -1) {
      return;
    }

    const contentKey = 'messages[' + index + '].content';
    const loadingKey = 'messages[' + index + '].loading';
    this.setData({
      [contentKey]: this.data.messages[index].content + text,
      [loadingKey]: false,
      streamStatus: '',
      scrollTo: 'scroll-bottom'
    });
  },

  finishStream() {
    if (this._streamFinished) {
      return;
    }

    if (this._decoder) {
      const tail = this._decoder.decode();
      if (tail) {
        this.consumeText(tail);
      }
    } else if (this._pendingUtf8Bytes && this._pendingUtf8Bytes.length) {
      const tail = this.flushPendingUtf8Bytes();
      if (tail) {
        this.consumeText(tail);
      }
    }

    if (this._sseBuffer) {
      const pendingEvent = this._sseBuffer;
      this._sseBuffer = '';
      this.consumeSseEvent(pendingEvent);
    }

    this._streamFinished = true;
    const index = this.data.messages.findIndex((message) => message.id === this._currentAiId);
    const nextData = {
      isGenerating: false,
      streamStatus: '',
      scrollTo: 'scroll-bottom'
    };

    if (index !== -1) {
      nextData['messages[' + index + '].loading'] = false;
      if (!this.data.messages[index].content) {
        nextData['messages[' + index + '].content'] = '我这次没有收到有效回复，请稍后再试一次。';
      }
    }

    this.setData(nextData);
  },

  failStream(message) {
    const index = this.data.messages.findIndex((item) => item.id === this._currentAiId);
    const nextData = {
      isGenerating: false,
      streamStatus: ''
    };

    if (index !== -1) {
      nextData['messages[' + index + '].content'] = message;
      nextData['messages[' + index + '].loading'] = false;
    }

    this._streamFinished = true;
    this.setData(nextData);
    wx.showToast({
      title: '连接失败',
      icon: 'none'
    });
  },

  abortStream() {
    if (this._requestTask && this._requestTask.abort) {
      this._requestTask.abort();
    }
    this._requestTask = null;
  },

  clearTypingTimer() {
    if (this._typingTimer) {
      clearTimeout(this._typingTimer);
      this._typingTimer = null;
    }
  },

  getToken() {
    return wx.getStorageSync(TOKEN_KEY) || wx.getStorageSync('token') || '';
  },

  decodeChunk(buffer) {
    if (!buffer) {
      return '';
    }

    if (this._decoder) {
      return this._decoder.decode(buffer, {
        stream: true
      });
    }

    const incoming = new Uint8Array(buffer);
    const bytes = new Uint8Array(this._pendingUtf8Bytes.length + incoming.length);

    bytes.set(this._pendingUtf8Bytes, 0);
    bytes.set(incoming, this._pendingUtf8Bytes.length);

    let text = '';
    let index = 0;

    while (index < bytes.length) {
      const first = bytes[index];

      if (first < 0x80) {
        text += String.fromCharCode(first);
        index += 1;
        continue;
      }

      let need = 0;
      let codePoint = 0;

      if (first >= 0xc2 && first <= 0xdf) {
        need = 2;
        codePoint = first & 0x1f;
      } else if (first >= 0xe0 && first <= 0xef) {
        need = 3;
        codePoint = first & 0x0f;
      } else if (first >= 0xf0 && first <= 0xf4) {
        need = 4;
        codePoint = first & 0x07;
      } else {
        text += '\uFFFD';
        index += 1;
        continue;
      }

      if (index + need > bytes.length) {
        break;
      }

      let valid = true;
      for (let offset = 1; offset < need; offset += 1) {
        const next = bytes[index + offset];
        if ((next & 0xc0) !== 0x80) {
          valid = false;
          break;
        }
        codePoint = (codePoint << 6) | (next & 0x3f);
      }

      if (!valid) {
        text += '\uFFFD';
        index += 1;
        continue;
      }

      text += this.codePointToString(codePoint);
      index += need;
    }

    this._pendingUtf8Bytes = Array.prototype.slice.call(bytes.slice(index));
    return text;
  },

  flushPendingUtf8Bytes() {
    const text = this._pendingUtf8Bytes.map(() => '\uFFFD').join('');
    this._pendingUtf8Bytes = [];
    return text;
  },

  codePointToString(codePoint) {
    if (codePoint <= 0xffff) {
      return String.fromCharCode(codePoint);
    }

    const offset = codePoint - 0x10000;
    return String.fromCharCode(
      0xd800 + (offset >> 10),
      0xdc00 + (offset & 0x3ff)
    );
  }
});
