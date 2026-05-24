import os

from langchain_chroma import Chroma
from langchain_core.documents import Document

from utils.config_handler import chroma_conf
from model.factory import embed_model
from langchain_text_splitters import RecursiveCharacterTextSplitter

from utils.file_handler import txt_loader, pdf_loader, listdir_with_allowed_type, get_file_md5_hex
from utils.logger_handler import logger
from utils.path_tool import get_abs_path

class VectorStoreService:
    def __init__(self):
        self.vector_store = Chroma(
            collection_name=chroma_conf['collection_name'],
            embedding_function=embed_model,
            persist_directory=chroma_conf['persist_directory']
        )

        self.spliter = RecursiveCharacterTextSplitter(
            chunk_size=chroma_conf["chunk_size"],
            chunk_overlap=chroma_conf["chunk_overlap"],
            separators=chroma_conf["separators"],
            length_function=len,
        )

    def get_retriever(self):
        return self.vector_store.as_retriever(search_kwargs={"k": chroma_conf["k"]})

    def load_document(self):
        def check_md5_hex(md5_hex):
            if not os.path.exists(get_abs_path(chroma_conf['md5_hex_store'])):
                open(get_abs_path(chroma_conf['md5_hex_store']), 'w').close()
                return False
            with open(get_abs_path(chroma_conf['md5_hex_store']), 'r', encoding='utf-8') as f:
                for line in f.readlines():
                    if line.strip() == md5_hex:
                        return True

                return False

        def save_md5_hex(md5_hex):
            with open(get_abs_path(chroma_conf['md5_hex_store']), 'a', encoding='utf-8') as f:
                f.write(md5_hex + '\n')

        def get_file_documents(readpath):
            if readpath.endswith('txt'):
                return txt_loader(readpath)
            if readpath.endswith('pdf'):
                return pdf_loader(readpath)

        allowed_files_path = listdir_with_allowed_type(get_abs_path(chroma_conf["data_path"]), tuple(chroma_conf["allow_knowledge_file_type"]))
        for p in allowed_files_path:
            md5_hex = get_file_md5_hex(p)

            if check_md5_hex(md5_hex):
                logger.info("File already processed, skipping: {}".format(p))

            try:
                documents = get_file_documents(p)
                if not documents:
                    logger.warning(f"No txt loaded from {p}. Skipping.")
                    continue

                sd: list[Document] = self.spliter.split_documents(documents)

                if not sd:
                    logger.warning(f"No chunks created from {p}. Skipping.")
                    continue

                self.vector_store.add_documents(sd)
                save_md5_hex(md5_hex)

                logger.info("File processed and added to vector store: {}".format(p))

            except Exception as e:
                logger.error(f"Error processing file {p}: {e}", exc_info=True)
                continue

if __name__ == '__main__':
    vs = VectorStoreService()
    vs.load_document()

    rt = vs.get_retriever()

    res = rt.invoke("迷路")

    for r in res:
        print(r.metadata)
        print(r.page_content)