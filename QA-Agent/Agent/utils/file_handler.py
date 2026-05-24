import os
from utils.logger_handler import logger
import hashlib
from langchain_core.documents import Document
from langchain_community.document_loaders import PyPDFLoader, TextLoader

def get_file_md5_hex(filepath):
    if not os.path.exists(filepath):
        logger.error(f"File not found: {filepath}")
        return

    if not os.path.isfile(filepath):
        logger.error(f"Not a file: {filepath}")
        return

    md5_obj = hashlib.md5()

    chunk_size = 4096  # 4KB

    try:
        with open(filepath, 'rb') as f:
            while chunk := f.read(chunk_size):
                md5_obj.update(chunk)
            md5_hex = md5_obj.hexdigest()
            return md5_hex
    except Exception as e:
        logger.error(f"Error calculating MD5 for {filepath}: {e}")
        return


def listdir_with_allowed_type(path, allowed_types: tuple[str]):
    files = []

    if not os.path.exists(path):
        logger.error(f"Path not found: {path}")
        return allowed_types

    for f in os.listdir(path):
        if f.endswith(allowed_types):
            files.append(os.path.join(path, f))
    return tuple(files)


def pdf_loader(filepath, password=None):
    return PyPDFLoader(filepath, password).load()

def txt_loader(filepath):
    return TextLoader(filepath, encoding="utf-8").load()