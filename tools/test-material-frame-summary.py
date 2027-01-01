import runpy
import unittest
from pathlib import Path

module = runpy.run_path(str(Path(__file__).with_name('material-frame-summary.py')))
summarize = module['summarize']
verdict = module['verdict']


class FrameSummaryTest(unittest.TestCase):
    def test_deadline_and_streak(self):
        durations = [1, 3, 4, 2, 5, 6, 7, 1, 2, 2]
        data = 'frames_ns total,deadline,draw,gpu dropped=2\n' + '\n'.join(
            f'{t * 1000000},2000000,500000,-1' for t in durations)
        row = summarize(data)
        self.assertEqual((50, 3, 7, 5, 2), tuple(row[key] for key in
                         ('latePct', 'streak', 'totalP95', 'overrunP95', 'missing')))

    def test_rounds_are_not_pooled(self):
        header = 'frames_ns total,deadline,draw,gpu dropped=0\n'
        data = 'runner output\n' + header + '1,2,3,4\n' * 10 + header + '4,3,2,1\n' * 12
        self.assertEqual([10, 12], [summarize(part)['frames'] for part in module['rounds'](data)])

    def test_boundary(self):
        self.assertNotIn('未达标', verdict(10, 4, 9, 7))
        self.assertEqual(2, verdict(10, 4, 9.1, 7.1).count('未达标'))

    def test_invalid_reference(self):
        self.assertEqual('无法判定', verdict(10, 10, 9, 7))
        self.assertEqual('无法判定', verdict(10, 8, float('nan'), 7))

    def test_crash_is_not_zero_jank(self):
        with self.assertRaises(ValueError):
            summarize('instrumentation failed')


if __name__ == '__main__':
    unittest.main()
