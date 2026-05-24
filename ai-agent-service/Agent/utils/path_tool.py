'''
This module provides utility functions for handling file paths within the project.
'''
import os

def get_project_root():
    """Returns the root directory of the project."""
    return os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def get_abs_path(relative_path):
    """Returns the absolute path given a relative path from the project root."""
    return os.path.join(get_project_root(), relative_path)