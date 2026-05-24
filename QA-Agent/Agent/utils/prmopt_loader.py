from utils.config_handler import prompts_conf
from utils.logger_handler import logger
from utils.path_tool import get_abs_path

def load_system_prompts():
    try:
        system_prompt_path = get_abs_path(prompts_conf['main_prompt_path'])
    except KeyError:
        logger.error("Missing 'system_prompt_path' in prompts configuration.")
        raise KeyError

    try:
        return open(system_prompt_path, 'r', encoding='utf-8').read()
    except Exception:
        logger.error(f"Failed to load system prompt from {system_prompt_path}.")
        raise Exception

def load_rag_prompts():
    try:
        rag_prompt_path = get_abs_path(prompts_conf['rag_summarize_prompt_path'])
    except KeyError:
        logger.error("Missing 'rag_prompt_path' in prompts configuration.")
        raise KeyError

    try:
        return open(rag_prompt_path, 'r', encoding='utf-8').read()
    except Exception:
        logger.error(f"Failed to load system prompt from {rag_prompt_path}.")
        raise Exception

def load_report_prompts():
    try:
        report_prompt_path = get_abs_path(prompts_conf['report_prompt_path'])
    except KeyError:
        logger.error("Missing 'report_prompt_path' in prompts configuration.")
        raise KeyError

    try:
        return open(report_prompt_path, 'r', encoding='utf-8').read()
    except Exception:
        logger.error(f"Failed to load system prompt from {report_prompt_path}.")
        raise Exception

if __name__ == '__main__':
    print(load_report_prompts())
