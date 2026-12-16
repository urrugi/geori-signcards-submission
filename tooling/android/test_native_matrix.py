import importlib.util
from pathlib import Path
import unittest
spec=importlib.util.spec_from_file_location('matrix',Path(__file__).with_name('run-native-matrix.py'));matrix=importlib.util.module_from_spec(spec);spec.loader.exec_module(matrix)
def block(code):return f'INSTRUMENTATION_STATUS: class=example.Test\nINSTRUMENTATION_STATUS: test=case\nINSTRUMENTATION_STATUS: numtests=1\nINSTRUMENTATION_STATUS_CODE: {code}\n'
class NativeParserTest(unittest.TestCase):
 def test_pass_failure_and_explicit_assumption_remain_distinct(self):
  for code in [0,-1,-2,-3,-4]:self.assertEqual(code,matrix.parse(block(code)+'INSTRUMENTATION_CODE: -1\n')[0]['code'])
 def test_abort_missing_and_duplicate_results_never_pass(self):
  for raw in [block(1),block(1)+'INSTRUMENTATION_CODE: -1\n',block(0)+block(0)+'INSTRUMENTATION_CODE: -1\n',block(0)+'INSTRUMENTATION_CODE: 0\n']:
   with self.assertRaises(AssertionError):matrix.parse(raw)
if __name__=='__main__':unittest.main()
