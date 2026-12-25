"""The scripted tester of .github/workflows/ios-check.yml: signs up in the demo app with the tools an
agent uses, and says after each action if the screen changed. Usage: python3 scripts/ios/check.py <dir>"""
import re
import subprocess
import sys
import time

CENTRE = re.compile(r'"([^"]*)".*centre=\((\d+),(\d+)\)')


def tool(*command):
    start = time.time()
    done = subprocess.run(command, capture_output=True, text=True, check=False)
    print(f"$ {' '.join(command[1:])}  (exit {done.returncode}, {time.time() - start:.1f} s)")
    if done.returncode or done.stderr.strip():
        print("  " + (done.stderr or done.stdout).strip()[-500:])
    return done.stdout


class Tester:
    def __init__(self, out):
        self.out, self.shots, self.seen, self.failed = out, 0, "", 0

    def look(self):
        self.shots += 1
        self.seen = tool("python3", "scripts/ios/screen.py", self.out, f"{self.shots:02}")
        print("  " + "\n  ".join(self.seen.strip().splitlines()[1:]))
        return self.seen

    def at(self, name):
        """The centre of the element with this text, or None."""
        for line in self.seen.splitlines():
            m = CENTRE.search(line)
            if m and name in line.rsplit(" centre=", 1)[0]:
                return m.group(2), m.group(3)
        return None

    def act(self, what, *command):
        before = self.seen
        tool(*command)
        changed = [x for x in self.look().splitlines()[1:]] != before.splitlines()[1:]
        self.failed += not changed
        print(f"{'ok' if changed else 'NOTHING CHANGED'}: {what}\n")

    def tap(self, name):
        place = self.at(name)
        if not place:
            self.failed += 1
            print(f"NOT ON THE SCREEN: {name}\n")
            return
        self.act(f"tap {name}", "bash", "scripts/ios/gesture.sh", "tap", *place)


def main():
    t = Tester(sys.argv[1])
    t.look()
    t.tap("Continue")   # an empty form shows an error
    for field, text in (("Name", "Anna"), ("Email", "anna@example.com"), ("Password", "longenough")):
        place = t.at(field)
        if place:
            tool("bash", "scripts/ios/gesture.sh", "tap", *place)
        t.act(f"type in {field}", "python3", "scripts/ios/type.py", text)
    t.tap("Continue")
    t.tap("Add")
    print(f"{t.failed} of the actions failed")
    return 1 if t.failed else 0


if __name__ == "__main__":
    sys.exit(main())
