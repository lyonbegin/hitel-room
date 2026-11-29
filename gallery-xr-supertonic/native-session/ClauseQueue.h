#pragma once
#include <condition_variable>
#include <deque>
#include <mutex>
#include <string>
#include <utility>

// Immediate FIFO: no text segmentation, length threshold, timer, or synthesis state.
// Keep the existing JNI class name for compatibility.
class ClauseQueue {
 public:
  void Append(std::u32string delta) {
    if (delta.empty()) return;
    {
      std::lock_guard<std::mutex> guard(mu_);
      if (closed_) return;
      queue_.push_back(std::move(delta));
    }
    ready_.notify_one();
  }
  void Finish() {
    {
      std::lock_guard<std::mutex> guard(mu_);
      closed_ = true;
    }
    ready_.notify_all();
  }
  void Cancel() {
    {
      std::lock_guard<std::mutex> guard(mu_);
      closed_ = true;
      queue_.clear();
    }
    ready_.notify_all();
  }
  bool Take(std::u32string *out) {
    std::unique_lock<std::mutex> guard(mu_);
    ready_.wait(guard, [&] { return closed_ || !queue_.empty(); });
    if (queue_.empty()) return false;
    *out = std::move(queue_.front());
    queue_.pop_front();
    return true;
  }
 private:
  std::mutex mu_;
  std::condition_variable ready_;
  std::deque<std::u32string> queue_;
  bool closed_ = false;
};
