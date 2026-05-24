import time

import streamlit as st
from agent.react_agent import ReactAgent

st.title("扫地机器人客服")
st.divider()

if "agent" not in st.session_state:
    st.session_state["agent"] = ReactAgent()
if "message" not in st.session_state:
    st.session_state["message"] = []
for mes in st.session_state["message"]:
    st.chat_message(mes["role"]).write(mes["content"])

prompt = st.chat_input()

if prompt:
    st.chat_message("user").write(prompt)
    st.session_state["message"].append({"role": "user", "content": prompt})

    response = []
    with st.spinner("机器人正在思考..."):
        res_stream = st.session_state["agent"].execute_stream(prompt)

        def capture(gener, cache):
            for chunk in gener:
                cache.append(chunk)

                for char in chunk:
                    time.sleep(0.01)
                    yield char

        st.chat_message("assistant").write_stream(capture(res_stream, response))
        st.session_state["message"].append({"role": "assistant", "content": response[-1]})
        st.rerun()
