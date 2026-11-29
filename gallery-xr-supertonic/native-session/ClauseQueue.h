#pragma once
#include <algorithm>
#include <condition_variable>
#include <cstdint>
#include <deque>
#include <mutex>
#include <string>

// Clause policy adapted from datmieu204/supertonic-realtime, streaming.py.
// Text is Unicode scalar values, so targets count Korean characters correctly.
class ClauseQueue {
 public:
  void Append(std::u32string delta) {
    std::lock_guard<std::mutex> guard(mu_);
    if (closed_) return;
    pending_ += delta;
    Drain(false);
    ready_.notify_one();
  }
  void Finish() {
    std::lock_guard<std::mutex> guard(mu_);
    if (!closed_) Drain(true);
    closed_ = true;
    ready_.notify_all();
  }
  void Cancel() {
    std::lock_guard<std::mutex> guard(mu_);
    closed_ = true;
    clauses_.clear();
    pending_.clear();
    ready_.notify_all();
  }
  bool Take(std::u32string *out) {
    std::unique_lock<std::mutex> guard(mu_);
    ready_.wait(guard, [&] { return closed_ || !clauses_.empty(); });
    if (clauses_.empty()) return false;
    *out = std::move(clauses_.front());
    clauses_.pop_front();
    return true;
  }
 private:
  static bool Space(char32_t c) {
    return (c >= 9 && c <= 13) || c == 32 || c == 0x85 || c == 0xa0 ||
           c == 0x1680 || (c >= 0x2000 && c <= 0x200a) || c == 0x2028 ||
           c == 0x2029 || c == 0x202f || c == 0x205f || c == 0x3000;
  }
  bool Abbreviation(size_t at) const {
    std::u32string tail = pending_.substr(at > 5 ? at - 5 : 0, std::min(at + 1, size_t(6)));
    for (auto &c : tail) if (c >= U'A' && c <= U'Z') c += 32;
    for (auto a : {U"mr.",U"mrs.",U"ms.",U"dr.",U"prof.",U"sr.",U"jr.",U"ph.d.",U"etc.",U"e.g.",U"i.e.",U"vs.",U"inc.",U"ltd.",U"co.",U"corp.",U"st.",U"ave.",U"blvd."}) {
      const std::u32string suffix(a);
      if (tail.size() >= suffix.size() && tail.compare(tail.size()-suffix.size(), suffix.size(), suffix)==0) return true;
    }
    return at && pending_[at-1] >= U'A' && pending_[at-1] <= U'Z' &&
           (at == 1 || Space(pending_[at-2]) || std::u32string(U"(\"'[").find(pending_[at-2]) != std::u32string::npos);
  }
  size_t Cut(bool finish) const {
    constexpr size_t target = 2;
    const size_t limit = pending_.size();
    const size_t floor = emitted_ ? target - 1 : 0;
    for (size_t i = floor; i < limit; ++i) {
      auto c = pending_[i];
      if (c == U'\n') return i + 1;
      if (std::u32string(U".!?…。！？").find(c) == std::u32string::npos || (c == U'.' && Abbreviation(i))) continue;
      size_t j = i + 1;
      while (j < pending_.size() && std::u32string(U"\"'’”)]}»›」』").find(pending_[j]) != std::u32string::npos) ++j;
      if (j < pending_.size() && Space(pending_[j])) return j;
    }
    if (limit < target) return finish ? limit : 0;
    for (size_t i = limit; i-- > floor;) {
      if (std::u32string(U",;:—–、，；").find(pending_[i]) != std::u32string::npos &&
          i+1 < pending_.size() && Space(pending_[i+1])) return i+1;
    }
    for (size_t i = limit; i-- > floor;) if (Space(pending_[i])) return i+1;
    // A two-character trigger is not permission to cut inside a word.
    return finish ? limit : 0;
  }
  void Drain(bool finish) {
    while (!pending_.empty()) {
      const auto end = Cut(finish);
      if (!end) break;
      auto clause = pending_.substr(0,end);
      pending_.erase(0,end);
      while (!clause.empty() && Space(clause.back())) clause.pop_back();
      const auto first = std::find_if_not(clause.begin(), clause.end(), Space);
      clause.erase(clause.begin(), first);
      if (!clause.empty()) { clauses_.push_back(std::move(clause)); ++emitted_; }
      auto start = std::find_if_not(pending_.begin(), pending_.end(), Space);
      pending_.erase(pending_.begin(), start);
    }
  }
  std::mutex mu_;
  std::condition_variable ready_;
  std::u32string pending_;
  std::deque<std::u32string> clauses_;
  size_t emitted_ = 0;
  bool closed_ = false;
};
